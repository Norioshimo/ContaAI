package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.NoExtractableTextException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.model.EmbeddingPurpose;
import xyz.orioportfolio.contaai.modules.documents.domain.model.ExtractedPage;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.EmbeddingGenerator;
import xyz.orioportfolio.contaai.modules.documents.domain.port.FileStorage;
import xyz.orioportfolio.contaai.modules.documents.domain.port.ProcessingPolicy;
import xyz.orioportfolio.contaai.modules.documents.domain.port.TextExtractor;
import xyz.orioportfolio.contaai.modules.documents.domain.port.TokenCounter;
import xyz.orioportfolio.contaai.modules.documents.domain.service.TextChunker;
import xyz.orioportfolio.contaai.modules.documents.domain.service.TextCleaner;

/**
 * Procesa el siguiente documento PENDING: lo reclama (queda en PROCESSING), extrae el texto, lo limpia, lo divide
 * en chunks y genera sus embeddings. Al final, en una sola transacción, reemplaza los chunks y lo marca COMPLETED.
 * <p>
 * Ante cualquier error registra el intento fallido ({@link Document#fail}): vuelve a PENDING o, sin intentos,
 * queda en FAILED. El mensaje guardado y el del log nunca llevan la API key.
 * <p>
 * No es transaccional en conjunto: el reclamo se confirma enseguida y la llamada a Gemini corre fuera de
 * cualquier transacción.
 */
@Service
public class ProcessNextDocumentUseCase {

	private static final Logger log = LoggerFactory.getLogger(ProcessNextDocumentUseCase.class);

	/** API keys de Google y parámetros {@code key=...} de una URL. */
	private static final Pattern SECRETS = Pattern.compile("AIza[0-9A-Za-z_\\-]{20,}|(?i)(key=)[^&\\s\"']+");

	private final DocumentRepository documentRepository;
	private final DocumentChunkRepository chunkRepository;
	private final FileStorage fileStorage;
	private final TextExtractor textExtractor;
	private final TokenCounter tokenCounter;
	private final EmbeddingGenerator embeddingGenerator;
	private final ProcessingPolicy policy;
	private final TransactionOperations transaction;
	private final Clock clock;
	private final TextCleaner textCleaner = new TextCleaner();

	public ProcessNextDocumentUseCase(DocumentRepository documentRepository, DocumentChunkRepository chunkRepository,
			FileStorage fileStorage, TextExtractor textExtractor, TokenCounter tokenCounter,
			EmbeddingGenerator embeddingGenerator, ProcessingPolicy policy, TransactionOperations transaction,
			Clock clock) {
		this.documentRepository = documentRepository;
		this.chunkRepository = chunkRepository;
		this.fileStorage = fileStorage;
		this.textExtractor = textExtractor;
		this.tokenCounter = tokenCounter;
		this.embeddingGenerator = embeddingGenerator;
		this.policy = policy;
		this.transaction = transaction;
		this.clock = clock;
	}

	/** Devuelve true si reclamó un documento (terminara bien o mal) y false si no había ninguno pendiente. */
	public boolean execute() {
		Optional<Document> claimed = documentRepository.claimNextPending();
		if (claimed.isEmpty()) {
			return false;
		}
		Document document = claimed.get();
		try {
			process(document);
		}
		catch (Exception ex) {
			registerFailure(document, ex);
		}
		return true;
	}

	private void process(Document document) throws IOException {
		List<ExtractedPage> pages;
		try (InputStream content = fileStorage.load(document.storageKey())) {
			pages = textExtractor.extract(content, document.fileType());
		}
		List<ExtractedPage> cleaned = pages.stream()
				.map(page -> new ExtractedPage(page.pageNumber(), textCleaner.clean(page.text())))
				.toList();
		List<TextChunker.Chunk> pieces = new TextChunker(tokenCounter, policy.chunkSizeTokens(),
				policy.chunkOverlapTokens()).split(cleaned);
		if (pieces.isEmpty()) {
			throw new NoExtractableTextException();
		}
		List<float[]> vectors = embeddingGenerator.embed(pieces.stream().map(TextChunker.Chunk::content).toList(),
				EmbeddingPurpose.DOCUMENT);
		if (vectors.size() != pieces.size()) {
			throw new IllegalStateException("Se generaron " + vectors.size() + " embeddings para " + pieces.size()
					+ " chunks.");
		}
		Instant now = clock.instant();
		List<DocumentChunk> chunks = new ArrayList<>(pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			TextChunker.Chunk piece = pieces.get(i);
			chunks.add(DocumentChunk.create(document, i, piece.content(), piece.pageNumber(), piece.tokenCount(),
					vectors.get(i), now));
		}
		transaction.executeWithoutResult(status -> {
			chunkRepository.replaceAll(document.id(), chunks);
			document.complete(chunks.size(), now);
			documentRepository.save(document);
		});
		log.info("Documento {} procesado: {} chunks", document.id(), chunks.size());
	}

	/**
	 * Registra el fallo sobre el estado guardado (la instancia en memoria puede haber cambiado antes de que la
	 * transacción final se deshiciera).
	 */
	private void registerFailure(Document claimed, Exception ex) {
		String message = safeMessage(ex);
		log.error("Falló el procesamiento del documento {} (intento {}): {}", claimed.id(), claimed.attempts(),
				message);
		log.debug("Detalle del fallo del documento {}", claimed.id(), ex);
		try {
			transaction.executeWithoutResult(status -> documentRepository.findById(claimed.id()).ifPresent(current -> {
				current.fail(message, policy.maxAttempts(), clock.instant());
				documentRepository.save(current);
			}));
		}
		catch (RuntimeException saveError) {
			log.error("No se pudo registrar el fallo del documento {}: {}", claimed.id(),
					sanitize(String.valueOf(saveError.getMessage())));
		}
	}

	/** Mensaje para el usuario: el de la excepción (o su tipo, si no tiene), sin secretos. */
	static String safeMessage(Throwable ex) {
		String message = ex.getMessage();
		if (message == null || message.isBlank()) {
			message = ex.getClass().getSimpleName();
		}
		return sanitize(message);
	}

	private static String sanitize(String message) {
		return SECRETS.matcher(message).replaceAll(match -> match.group(1) != null ? "key=***" : "***");
	}
}

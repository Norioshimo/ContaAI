package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionOperations;

import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.model.EmbeddingPurpose;
import xyz.orioportfolio.contaai.modules.documents.domain.model.ExtractedPage;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.EmbeddingGenerator;
import xyz.orioportfolio.contaai.modules.documents.domain.port.FileStorage;
import xyz.orioportfolio.contaai.modules.documents.domain.port.ProcessingPolicy;
import xyz.orioportfolio.contaai.modules.documents.domain.port.TextExtractor;
import xyz.orioportfolio.contaai.modules.documents.domain.port.TokenCounter;

class ProcessNextDocumentUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");
	private static final TokenCounter WORDS = text -> text.isBlank() ? 0 : text.strip().split("\\s+").length;

	private final DocumentRepository documentRepository = mock(DocumentRepository.class);
	private final DocumentChunkRepository chunkRepository = mock(DocumentChunkRepository.class);
	private final FileStorage fileStorage = mock(FileStorage.class);
	private final TextExtractor textExtractor = mock(TextExtractor.class);
	private final EmbeddingGenerator embeddingGenerator = mock(EmbeddingGenerator.class);

	private ProcessNextDocumentUseCase useCase;
	private Document document;

	@BeforeEach
	void setUp() {
		ProcessingPolicy policy = new Policy(5, 1, 3, Duration.ofMinutes(15));
		useCase = new ProcessNextDocumentUseCase(documentRepository, chunkRepository, fileStorage, textExtractor,
				WORDS, embeddingGenerator, policy, TransactionOperations.withoutTransaction(),
				Clock.fixed(NOW, ZoneOffset.UTC));
		document = claimedDocument(1);
		when(fileStorage.load(document.storageKey())).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
	}

	@Test
	void sinPendientes_devuelveFalse() {
		when(documentRepository.claimNextPending()).thenReturn(Optional.empty());

		assertThat(useCase.execute()).isFalse();
		verifyNoInteractions(textExtractor, embeddingGenerator, chunkRepository);
	}

	@Test
	void procesaElDocumento_guardaLosChunksYLoMarcaCompleted() {
		when(documentRepository.claimNextPending()).thenReturn(Optional.of(document));
		when(textExtractor.extract(any(), eq(FileType.PDF))).thenReturn(List.of(
				new ExtractedPage(1, "uno dos tres\n\ncuatro cinco seis"),
				new ExtractedPage(2, "  siete   ocho\u0000 ")));
		when(embeddingGenerator.embed(anyList(), eq(EmbeddingPurpose.DOCUMENT)))
				.thenAnswer(inv -> ((List<?>) inv.getArgument(0)).stream().map(t -> new float[] { 1f }).toList());

		assertThat(useCase.execute()).isTrue();

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<DocumentChunk>> chunks = ArgumentCaptor.forClass(List.class);
		verify(chunkRepository).replaceAll(eq(document.id()), chunks.capture());
		assertThat(chunks.getValue()).extracting(DocumentChunk::content)
				.containsExactly("uno dos tres", "tres\n\ncuatro cinco seis", "siete ocho");
		assertThat(chunks.getValue()).extracting(DocumentChunk::pageNumber).containsExactly(1, 1, 2);
		assertThat(chunks.getValue()).extracting(DocumentChunk::chunkIndex).containsExactly(0, 1, 2);
		assertThat(chunks.getValue()).extracting(DocumentChunk::companyId).containsOnly(document.companyId());

		ArgumentCaptor<Document> saved = ArgumentCaptor.forClass(Document.class);
		verify(documentRepository).save(saved.capture());
		assertThat(saved.getValue().status()).isEqualTo(DocumentStatus.COMPLETED);
		assertThat(saved.getValue().totalChunks()).isEqualTo(3);
		assertThat(saved.getValue().processedAt()).isEqualTo(NOW);
	}

	@Test
	void sinTexto_fallaConNoExtractableText() {
		when(documentRepository.claimNextPending()).thenReturn(Optional.of(document));
		when(documentRepository.findById(document.id())).thenReturn(Optional.of(claimedDocument(3)));
		when(textExtractor.extract(any(), any())).thenReturn(List.of(new ExtractedPage(1, " "), new ExtractedPage(2, "")));

		assertThat(useCase.execute()).isTrue();

		Document failed = savedDocument();
		assertThat(failed.status()).isEqualTo(DocumentStatus.FAILED);
		assertThat(failed.errorMessage())
				.isEqualTo("El documento no contiene texto extraíble (puede ser un PDF escaneado)");
		verifyNoInteractions(embeddingGenerator, chunkRepository);
	}

	@Test
	void errorDeGemini_conIntentosRestantes_vuelveAPendingSinLaApiKey() {
		when(documentRepository.claimNextPending()).thenReturn(Optional.of(document));
		when(documentRepository.findById(document.id())).thenReturn(Optional.of(claimedDocument(1)));
		when(textExtractor.extract(any(), any())).thenReturn(List.of(new ExtractedPage(1, "texto")));
		when(embeddingGenerator.embed(anyList(), any())).thenThrow(new IllegalStateException(
				"400 API key not valid: AIzaSyA1234567890abcdefghijklmnopqrstuv, url=https://x?key=secreto123"));

		assertThat(useCase.execute()).isTrue();

		Document failed = savedDocument();
		assertThat(failed.status()).isEqualTo(DocumentStatus.PENDING);
		assertThat(failed.errorMessage()).contains("API key not valid")
				.doesNotContain("AIzaSyA1234567890abcdefghijklmnopqrstuv").doesNotContain("secreto123");
		verify(chunkRepository, never()).replaceAll(any(), anyList());
	}

	@Test
	void safeMessage_sinMensaje_usaElTipoDeLaExcepcion() {
		assertThat(ProcessNextDocumentUseCase.safeMessage(new NullPointerException())).isEqualTo("NullPointerException");
	}

	private Document savedDocument() {
		ArgumentCaptor<Document> saved = ArgumentCaptor.forClass(Document.class);
		verify(documentRepository).save(saved.capture());
		return saved.getValue();
	}

	/** Documento en PROCESSING con {@code attempts} intentos, como lo deja el reclamo. */
	private Document claimedDocument(int attempts) {
		UUID id = document != null ? document.id() : Document.newId();
		UUID companyId = document != null ? document.companyId() : UUID.randomUUID();
		return Document.restore(id, companyId, UUID.randomUUID(), DocumentFilename.sanitize("a.pdf"), FileType.PDF,
				"application/pdf", 10, "a".repeat(64), companyId + "/" + id + ".pdf", DocumentStatus.PROCESSING, null,
				null, attempts, NOW, null, NOW, NOW);
	}

	private record Policy(int chunkSizeTokens, int chunkOverlapTokens, int maxAttempts, Duration staleAfter)
			implements ProcessingPolicy {
	}
}

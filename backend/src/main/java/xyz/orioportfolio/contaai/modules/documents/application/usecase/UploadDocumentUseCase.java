package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.command.UploadDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.service.DocumentResults;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentAlreadyExistsException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.FileStorage;
import xyz.orioportfolio.contaai.modules.documents.domain.port.MediaTypeDetector;

/**
 * Carga un archivo: valida nombre, tipo, tamaño y MIME real; lo guarda calculando el SHA-256 en streaming
 * (una sola lectura del stream), rechaza el duplicado de la empresa y registra el documento en PENDING.
 * Si algo falla después de guardar el archivo, el archivo se borra.
 */
@Service
public class UploadDocumentUseCase {

	private static final Logger log = LoggerFactory.getLogger(UploadDocumentUseCase.class);

	private final DocumentRepository documentRepository;
	private final FileStorage fileStorage;
	private final MediaTypeDetector mediaTypeDetector;
	private final DocumentResults documentResults;
	private final Clock clock;

	public UploadDocumentUseCase(DocumentRepository documentRepository, FileStorage fileStorage,
			MediaTypeDetector mediaTypeDetector, DocumentResults documentResults, Clock clock) {
		this.documentRepository = documentRepository;
		this.fileStorage = fileStorage;
		this.mediaTypeDetector = mediaTypeDetector;
		this.documentResults = documentResults;
		this.clock = clock;
	}

	@Transactional
	public DocumentResult execute(UploadDocumentCommand command) {
		DocumentFilename filename = DocumentFilename.sanitize(command.filename());
		FileType fileType = FileType.fromFilename(filename);
		Document.ensureNotEmpty(command.size());

		InputStream content = command.content().markSupported() ? command.content()
				: new BufferedInputStream(command.content());
		String mimeType = mediaTypeDetector.detect(content, filename.value());
		fileType.ensureMatches(mimeType);

		UUID documentId = Document.newId();
		MessageDigest digest = sha256();
		String storageKey = fileStorage.store(command.companyId(), documentId, fileType.extension(),
				new DigestInputStream(content, digest));
		String checksum = HexFormat.of().formatHex(digest.digest());
		try {
			documentRepository.findByChecksum(command.companyId(), checksum).ifPresent(existing -> {
				throw new DocumentAlreadyExistsException(existing.filename().value());
			});
			Document document = Document.create(documentId, command.companyId(), command.uploadedBy(), filename,
					fileType, mimeType, command.size(), checksum, storageKey, clock.instant());
			return documentResults.of(documentRepository.save(document));
		}
		catch (RuntimeException ex) {
			discard(storageKey, ex);
			throw ex;
		}
	}

	/** Limpieza compensatoria: el archivo guardado no debe quedar sin su fila. */
	private void discard(String storageKey, RuntimeException cause) {
		try {
			fileStorage.delete(storageKey);
		}
		catch (RuntimeException ex) {
			log.warn("No se pudo borrar el archivo huérfano {}", storageKey, ex);
			cause.addSuppressed(ex);
		}
	}

	private static MessageDigest sha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 no disponible", ex);
		}
	}
}

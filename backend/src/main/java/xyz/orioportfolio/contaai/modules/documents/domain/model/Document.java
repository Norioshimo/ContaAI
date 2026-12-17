package xyz.orioportfolio.contaai.modules.documents.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentBeingProcessedException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.EmptyFileException;

/**
 * Documento de una empresa. El archivo vive en {@code FileStorage} bajo {@link #storageKey()}; aquí quedan sus
 * datos y el estado del procesamiento. Al cargarse queda en {@link DocumentStatus#PENDING}.
 */
public class Document {

	private static final Pattern SHA256_HEX = Pattern.compile("[0-9a-f]{64}");

	private final UUID id;
	private final UUID companyId;
	private final UUID uploadedBy;
	private final DocumentFilename filename;
	private final FileType fileType;
	private final String mimeType;
	private final long fileSize;
	private final String checksumSha256;
	private final String storageKey;
	private DocumentStatus status;
	private Integer totalChunks;
	private String errorMessage;
	private int attempts;
	private Instant processingStartedAt;
	private Instant processedAt;
	private final Instant createdAt;
	private Instant updatedAt;

	private Document(UUID id, UUID companyId, UUID uploadedBy, DocumentFilename filename, FileType fileType,
			String mimeType, long fileSize, String checksumSha256, String storageKey, DocumentStatus status,
			Integer totalChunks, String errorMessage, int attempts, Instant processingStartedAt, Instant processedAt,
			Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "id");
		this.companyId = Objects.requireNonNull(companyId, "companyId");
		this.uploadedBy = Objects.requireNonNull(uploadedBy, "uploadedBy");
		this.filename = Objects.requireNonNull(filename, "filename");
		this.fileType = Objects.requireNonNull(fileType, "fileType");
		this.mimeType = requireText(mimeType, "mimeType");
		this.fileSize = fileSize;
		this.checksumSha256 = requireChecksum(checksumSha256);
		this.storageKey = requireText(storageKey, "storageKey");
		this.status = Objects.requireNonNull(status, "status");
		this.totalChunks = totalChunks;
		this.errorMessage = errorMessage;
		this.attempts = attempts;
		this.processingStartedAt = processingStartedAt;
		this.processedAt = processedAt;
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
		this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
	}

	/** Id de un documento nuevo. Se pide antes de {@link #create} porque forma parte de la clave de almacenamiento. */
	public static UUID newId() {
		return UUID.randomUUID();
	}

	/** Alta de un documento recién cargado: queda en PENDING, sin intentos de procesamiento. */
	public static Document create(UUID id, UUID companyId, UUID uploadedBy, DocumentFilename filename,
			FileType fileType, String mimeType, long fileSize, String checksumSha256, String storageKey, Instant now) {
		ensureNotEmpty(fileSize);
		return new Document(id, companyId, uploadedBy, filename, fileType, mimeType, fileSize, checksumSha256,
				storageKey, DocumentStatus.PENDING, null, null, 0, null, null, now, now);
	}

	/** Reconstruye un documento ya persistido. */
	public static Document restore(UUID id, UUID companyId, UUID uploadedBy, DocumentFilename filename,
			FileType fileType, String mimeType, long fileSize, String checksumSha256, String storageKey,
			DocumentStatus status, Integer totalChunks, String errorMessage, int attempts, Instant processingStartedAt,
			Instant processedAt, Instant createdAt, Instant updatedAt) {
		return new Document(id, companyId, uploadedBy, filename, fileType, mimeType, fileSize, checksumSha256,
				storageKey, status, totalChunks, errorMessage, attempts, processingStartedAt, processedAt, createdAt,
				updatedAt);
	}

	/** Un archivo sin contenido no se acepta. */
	public static void ensureNotEmpty(long fileSize) {
		if (fileSize <= 0) {
			throw new EmptyFileException();
		}
	}

	/** Un documento que se está procesando no se puede eliminar. */
	public void ensureDeletable() {
		if (status == DocumentStatus.PROCESSING) {
			throw new DocumentBeingProcessedException(id);
		}
	}

	private static String requireText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("El documento debe tener " + field + ".");
		}
		return value;
	}

	private static String requireChecksum(String checksum) {
		if (checksum == null || !SHA256_HEX.matcher(checksum).matches()) {
			throw new IllegalArgumentException("El checksum debe ser un SHA-256 en hexadecimal (minúsculas).");
		}
		return checksum;
	}

	public UUID id() {
		return id;
	}

	public UUID companyId() {
		return companyId;
	}

	public UUID uploadedBy() {
		return uploadedBy;
	}

	public DocumentFilename filename() {
		return filename;
	}

	public FileType fileType() {
		return fileType;
	}

	public String mimeType() {
		return mimeType;
	}

	public long fileSize() {
		return fileSize;
	}

	public String checksumSha256() {
		return checksumSha256;
	}

	public String storageKey() {
		return storageKey;
	}

	public DocumentStatus status() {
		return status;
	}

	public Integer totalChunks() {
		return totalChunks;
	}

	public String errorMessage() {
		return errorMessage;
	}

	public int attempts() {
		return attempts;
	}

	public Instant processingStartedAt() {
		return processingStartedAt;
	}

	public Instant processedAt() {
		return processedAt;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}
}

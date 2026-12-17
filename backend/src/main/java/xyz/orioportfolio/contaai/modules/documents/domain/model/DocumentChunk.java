package xyz.orioportfolio.contaai.modules.documents.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Fragmento del texto de un documento con su embedding. Lleva el {@code companyId} del documento para que la
 * búsqueda vectorial filtre por empresa sin cruzar tablas. {@code pageNumber} es null en DOCX y TXT.
 */
public final class DocumentChunk {

	private final UUID id;
	private final UUID companyId;
	private final UUID documentId;
	private final int chunkIndex;
	private final String content;
	private final Integer pageNumber;
	private final int tokenCount;
	private final float[] embedding;
	private final Instant createdAt;

	private DocumentChunk(UUID id, UUID companyId, UUID documentId, int chunkIndex, String content,
			Integer pageNumber, int tokenCount, float[] embedding, Instant createdAt) {
		this.id = Objects.requireNonNull(id, "id");
		this.companyId = Objects.requireNonNull(companyId, "companyId");
		this.documentId = Objects.requireNonNull(documentId, "documentId");
		if (chunkIndex < 0) {
			throw new IllegalArgumentException("chunkIndex no puede ser negativo.");
		}
		if (content == null || content.isBlank()) {
			throw new IllegalArgumentException("Un chunk debe tener contenido.");
		}
		if (pageNumber != null && pageNumber < 1) {
			throw new IllegalArgumentException("pageNumber empieza en 1.");
		}
		if (tokenCount < 1) {
			throw new IllegalArgumentException("tokenCount debe ser mayor que 0.");
		}
		Objects.requireNonNull(embedding, "embedding");
		this.chunkIndex = chunkIndex;
		this.content = content;
		this.pageNumber = pageNumber;
		this.tokenCount = tokenCount;
		this.embedding = embedding.clone();
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
	}

	/** Chunk nuevo del documento indicado; toma la empresa del documento. */
	public static DocumentChunk create(Document document, int chunkIndex, String content, Integer pageNumber,
			int tokenCount, float[] embedding, Instant now) {
		return new DocumentChunk(UUID.randomUUID(), document.companyId(), document.id(), chunkIndex, content,
				pageNumber, tokenCount, embedding, now);
	}

	/** Reconstruye un chunk ya persistido. */
	public static DocumentChunk restore(UUID id, UUID companyId, UUID documentId, int chunkIndex, String content,
			Integer pageNumber, int tokenCount, float[] embedding, Instant createdAt) {
		return new DocumentChunk(id, companyId, documentId, chunkIndex, content, pageNumber, tokenCount, embedding,
				createdAt);
	}

	public UUID id() {
		return id;
	}

	public UUID companyId() {
		return companyId;
	}

	public UUID documentId() {
		return documentId;
	}

	public int chunkIndex() {
		return chunkIndex;
	}

	public String content() {
		return content;
	}

	public Integer pageNumber() {
		return pageNumber;
	}

	public int tokenCount() {
		return tokenCount;
	}

	public float[] embedding() {
		return embedding.clone();
	}

	public Instant createdAt() {
		return createdAt;
	}
}

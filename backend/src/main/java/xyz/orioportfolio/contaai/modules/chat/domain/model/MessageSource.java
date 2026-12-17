package xyz.orioportfolio.contaai.modules.chat.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Fuente citada por una respuesta. El nombre del archivo es una copia: {@code documentId} y {@code chunkId} quedan
 * en null si el documento se elimina.
 */
public record MessageSource(UUID id, int ref, UUID documentId, UUID chunkId, String filename, Integer pageNumber,
		double relevanceScore, String excerpt) {

	public MessageSource {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(filename, "filename");
		Objects.requireNonNull(excerpt, "excerpt");
	}

	public static MessageSource create(int ref, UUID documentId, UUID chunkId, String filename, Integer pageNumber,
			double relevanceScore, String excerpt) {
		return new MessageSource(UUID.randomUUID(), ref, documentId, chunkId, filename, pageNumber, relevanceScore,
				excerpt);
	}
}

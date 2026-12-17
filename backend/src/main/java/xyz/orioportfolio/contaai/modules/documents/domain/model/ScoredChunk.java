package xyz.orioportfolio.contaai.modules.documents.domain.model;

import java.util.UUID;

/** Chunk recuperado por similitud: {@code score} es la similitud coseno con la consulta (1 = idéntico). */
public record ScoredChunk(UUID chunkId, UUID documentId, String filename, Integer pageNumber, String content,
		double score) {
}

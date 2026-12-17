package xyz.orioportfolio.contaai.modules.documents.application.result;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.domain.model.ScoredChunk;

public record ChunkMatch(UUID chunkId, UUID documentId, String filename, Integer pageNumber, String content,
		double score) {

	public static ChunkMatch from(ScoredChunk chunk) {
		return new ChunkMatch(chunk.chunkId(), chunk.documentId(), chunk.filename(), chunk.pageNumber(),
				chunk.content(), chunk.score());
	}
}

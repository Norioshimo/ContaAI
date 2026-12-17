package xyz.orioportfolio.contaai.modules.documents.application.result;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;

/** Un chunk de un documento, sin su embedding. {@code pageNumber} es null en DOCX y TXT. */
public record DocumentChunkResult(UUID id, int chunkIndex, Integer pageNumber, int tokenCount, String content) {

	public static DocumentChunkResult from(DocumentChunk chunk) {
		return new DocumentChunkResult(chunk.id(), chunk.chunkIndex(), chunk.pageNumber(), chunk.tokenCount(),
				chunk.content());
	}
}

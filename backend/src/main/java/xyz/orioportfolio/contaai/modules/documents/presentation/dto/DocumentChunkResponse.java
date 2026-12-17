package xyz.orioportfolio.contaai.modules.documents.presentation.dto;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentChunkResult;

/** Chunk de un documento; {@code pageNumber} es null en DOCX y TXT. */
public record DocumentChunkResponse(UUID id, int chunkIndex, Integer pageNumber, int tokenCount, String content) {

	public static DocumentChunkResponse from(DocumentChunkResult result) {
		return new DocumentChunkResponse(result.id(), result.chunkIndex(), result.pageNumber(), result.tokenCount(),
				result.content());
	}
}

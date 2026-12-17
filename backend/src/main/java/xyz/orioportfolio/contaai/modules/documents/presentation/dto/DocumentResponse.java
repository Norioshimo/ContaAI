package xyz.orioportfolio.contaai.modules.documents.presentation.dto;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;

public record DocumentResponse(UUID id, String filename, String fileType, long fileSize, String status,
		Integer totalChunks, String errorMessage, int attempts, UploadedBy uploadedBy, Instant createdAt,
		Instant processedAt) {

	/** Usuario que cargó el documento; {@code name} es null si el usuario ya no existe. */
	public record UploadedBy(UUID id, String name) {
	}

	public static DocumentResponse from(DocumentResult result) {
		return new DocumentResponse(result.id(), result.filename(), result.fileType(), result.fileSize(),
				result.status(), result.totalChunks(), result.errorMessage(), result.attempts(),
				new UploadedBy(result.uploadedById(), result.uploadedByName()), result.createdAt(),
				result.processedAt());
	}
}

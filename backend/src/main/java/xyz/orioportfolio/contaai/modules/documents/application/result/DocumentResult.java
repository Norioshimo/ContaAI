package xyz.orioportfolio.contaai.modules.documents.application.result;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;

/** Datos de un documento, con el nombre de quien lo cargó (null si el usuario ya no existe). */
public record DocumentResult(UUID id, String filename, String fileType, long fileSize, String status,
		Integer totalChunks, String errorMessage, int attempts, UUID uploadedById, String uploadedByName,
		Instant createdAt, Instant processedAt) {

	public static DocumentResult from(Document document, String uploadedByName) {
		return new DocumentResult(document.id(), document.filename().value(), document.fileType().name(),
				document.fileSize(), document.status().name(), document.totalChunks(), document.errorMessage(),
				document.attempts(), document.uploadedBy(), uploadedByName, document.createdAt(),
				document.processedAt());
	}
}

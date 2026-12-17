package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;

final class DocumentMapper {

	private DocumentMapper() {
	}

	static Document toDomain(DocumentJpaEntity entity) {
		return Document.restore(entity.getId(), entity.getCompanyId(), entity.getUploadedBy(),
				new DocumentFilename(entity.getFilename()), entity.getFileType(), entity.getMimeType(),
				entity.getFileSize(), entity.getChecksumSha256(), entity.getStorageKey(), entity.getStatus(),
				entity.getTotalChunks(), entity.getErrorMessage(), entity.getAttempts(),
				entity.getProcessingStartedAt(), entity.getProcessedAt(), entity.getCreatedAt(), entity.getUpdatedAt());
	}

	static DocumentJpaEntity toJpa(Document document) {
		DocumentJpaEntity entity = new DocumentJpaEntity();
		entity.setId(document.id());
		entity.setCompanyId(document.companyId());
		entity.setUploadedBy(document.uploadedBy());
		entity.setFilename(document.filename().value());
		entity.setFileType(document.fileType());
		entity.setMimeType(document.mimeType());
		entity.setFileSize(document.fileSize());
		entity.setChecksumSha256(document.checksumSha256());
		entity.setStorageKey(document.storageKey());
		entity.setStatus(document.status());
		entity.setTotalChunks(document.totalChunks());
		entity.setErrorMessage(document.errorMessage());
		entity.setAttempts(document.attempts());
		entity.setProcessingStartedAt(document.processingStartedAt());
		entity.setProcessedAt(document.processedAt());
		entity.setCreatedAt(document.createdAt());
		entity.setUpdatedAt(document.updatedAt());
		return entity;
	}
}

package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;

final class DocumentChunkMapper {

	private DocumentChunkMapper() {
	}

	static DocumentChunk toDomain(DocumentChunkJpaEntity entity) {
		return DocumentChunk.restore(entity.getId(), entity.getCompanyId(), entity.getDocumentId(),
				entity.getChunkIndex(), entity.getContent(), entity.getPageNumber(), entity.getTokenCount(),
				entity.getEmbedding(), entity.getCreatedAt());
	}

	static DocumentChunkJpaEntity toJpa(DocumentChunk chunk) {
		DocumentChunkJpaEntity entity = new DocumentChunkJpaEntity();
		entity.setId(chunk.id());
		entity.setCompanyId(chunk.companyId());
		entity.setDocumentId(chunk.documentId());
		entity.setChunkIndex(chunk.chunkIndex());
		entity.setContent(chunk.content());
		entity.setPageNumber(chunk.pageNumber());
		entity.setTokenCount(chunk.tokenCount());
		entity.setEmbedding(chunk.embedding());
		entity.setCreatedAt(chunk.createdAt());
		return entity;
	}
}

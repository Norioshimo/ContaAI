package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@Repository
public class DocumentChunkRepositoryAdapter implements DocumentChunkRepository {

	private static final Sort BY_INDEX = Sort.by("chunkIndex");

	private final SpringDataDocumentChunkRepository springDataRepository;

	DocumentChunkRepositoryAdapter(SpringDataDocumentChunkRepository springDataRepository) {
		this.springDataRepository = springDataRepository;
	}

	/** Primero borra (y hace flush) para que los nuevos índices no choquen con {@code ux_chunk_document_index}. */
	@Override
	public void replaceAll(UUID documentId, List<DocumentChunk> chunks) {
		springDataRepository.deleteByDocumentId(documentId);
		springDataRepository.saveAllAndFlush(chunks.stream().map(DocumentChunkMapper::toJpa).toList());
	}

	@Override
	public PageResult<DocumentChunk> findByDocument(UUID companyId, UUID documentId, PageQuery query) {
		Page<DocumentChunkJpaEntity> page = springDataRepository.findByCompanyIdAndDocumentId(companyId, documentId,
				PageRequest.of(query.page(), query.size(), BY_INDEX));
		return PageResult.of(page.getContent().stream().map(DocumentChunkMapper::toDomain).toList(), query,
				page.getTotalElements());
	}
}

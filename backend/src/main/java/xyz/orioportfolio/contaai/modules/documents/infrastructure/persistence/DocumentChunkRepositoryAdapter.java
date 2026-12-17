package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.model.ScoredChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@Repository
public class DocumentChunkRepositoryAdapter implements DocumentChunkRepository {

	private static final Sort BY_INDEX = Sort.by("chunkIndex");

	private static final String SEARCH_SIMILAR = """
			SELECT c.id, c.document_id, d.filename, c.page_number, c.content,
			       1 - (c.embedding <=> CAST(? AS vector)) AS score
			FROM document_chunk c
			JOIN document d ON d.id = c.document_id
			WHERE c.company_id = ?
			  AND d.status = 'COMPLETED'
			ORDER BY c.embedding <=> CAST(? AS vector)
			LIMIT ?
			""";

	private final SpringDataDocumentChunkRepository springDataRepository;
	private final JdbcTemplate jdbcTemplate;

	DocumentChunkRepositoryAdapter(SpringDataDocumentChunkRepository springDataRepository, JdbcTemplate jdbcTemplate) {
		this.springDataRepository = springDataRepository;
		this.jdbcTemplate = jdbcTemplate;
	}

	/**
	 * {@code hnsw.iterative_scan} hace que el índice siga buscando cuando el filtro por empresa descarta
	 * candidatos; {@code SET LOCAL} solo vale en la transacción de la consulta. Con {@code relaxed_order} las filas
	 * pueden llegar algo desordenadas, así que se ordenan aquí.
	 */
	@Override
	@Transactional(readOnly = true)
	public List<ScoredChunk> searchSimilar(UUID companyId, float[] vector, int topK) {
		jdbcTemplate.execute("SET LOCAL hnsw.iterative_scan = relaxed_order");
		String literal = Arrays.toString(vector);
		List<ScoredChunk> matches = jdbcTemplate.query(SEARCH_SIMILAR,
				(row, index) -> new ScoredChunk(row.getObject("id", UUID.class),
						row.getObject("document_id", UUID.class), row.getString("filename"),
						row.getObject("page_number", Integer.class), row.getString("content"),
						row.getDouble("score")),
				literal, companyId, literal, topK);
		return matches.stream().sorted(Comparator.comparingDouble(ScoredChunk::score).reversed()).toList();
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

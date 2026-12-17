package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@Repository
public class DocumentRepositoryAdapter implements DocumentRepository {

	private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

	private final SpringDataDocumentRepository springDataRepository;
	private final EntityManager entityManager;

	DocumentRepositoryAdapter(SpringDataDocumentRepository springDataRepository, EntityManager entityManager) {
		this.springDataRepository = springDataRepository;
		this.entityManager = entityManager;
	}

	/** Hace flush para que una violación de unicidad salte aquí y no al confirmar la transacción. */
	@Override
	public Document save(Document document) {
		return DocumentMapper.toDomain(springDataRepository.saveAndFlush(DocumentMapper.toJpa(document)));
	}

	@Override
	public Optional<Document> findByIdAndCompanyId(UUID id, UUID companyId) {
		return springDataRepository.findByIdAndCompanyId(id, companyId).map(DocumentMapper::toDomain);
	}

	@Override
	public Optional<Document> findByChecksum(UUID companyId, String checksumSha256) {
		return springDataRepository.findByCompanyIdAndChecksumSha256(companyId, checksumSha256)
				.map(DocumentMapper::toDomain);
	}

	@Override
	public PageResult<Document> search(UUID companyId, DocumentStatus status, String q, PageQuery query) {
		Page<DocumentJpaEntity> page = springDataRepository.findAll(matching(companyId, status, q),
				PageRequest.of(query.page(), query.size(), NEWEST_FIRST));
		return PageResult.of(page.getContent().stream().map(DocumentMapper::toDomain).toList(), query,
				page.getTotalElements());
	}

	@Override
	public Map<DocumentStatus, Long> countByStatus(UUID companyId) {
		return springDataRepository.countByStatus(companyId).stream()
				.collect(Collectors.toMap(SpringDataDocumentRepository.StatusCount::getStatus,
						SpringDataDocumentRepository.StatusCount::getTotal));
	}

	@Override
	public void delete(UUID id, UUID companyId) {
		springDataRepository.deleteByIdAndCompanyId(id, companyId);
	}

	/**
	 * Transacción propia (o la del llamador): al confirmarse, el documento queda en PROCESSING para todos y
	 * el resto del procesamiento corre fuera de ella.
	 */
	@Override
	@Transactional
	public Optional<Document> claimNextPending() {
		// refresh: si el documento ya estaba cargado en esta transacción, Hibernate devuelve esa instancia sin el
		// estado que dejó el UPDATE.
		return springDataRepository.claimNextPending().stream().findFirst().map(entity -> {
			entityManager.refresh(entity);
			return DocumentMapper.toDomain(entity);
		});
	}

	@Override
	public List<Document> findStaleProcessing(Instant olderThan) {
		return springDataRepository.findByStatusAndProcessingStartedAtBefore(DocumentStatus.PROCESSING, olderThan)
				.stream().map(DocumentMapper::toDomain).toList();
	}

	@Override
	public Optional<Document> findById(UUID id) {
		return springDataRepository.findById(id).map(DocumentMapper::toDomain);
	}

	/** Siempre filtra por empresa; estado y texto se aplican solo si vienen informados. */
	private static Specification<DocumentJpaEntity> matching(UUID companyId, DocumentStatus status, String q) {
		return (root, cq, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("companyId"), companyId));
			if (status != null) {
				predicates.add(cb.equal(root.get("status"), status));
			}
			if (q != null && !q.isBlank()) {
				String pattern = "%" + q.strip().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.like(cb.lower(root.get("filename")), pattern));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}
}

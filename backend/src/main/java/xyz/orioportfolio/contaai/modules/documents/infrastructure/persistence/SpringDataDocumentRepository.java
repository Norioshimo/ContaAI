package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;

interface SpringDataDocumentRepository extends JpaRepository<DocumentJpaEntity, UUID>,
		JpaSpecificationExecutor<DocumentJpaEntity> {

	Optional<DocumentJpaEntity> findByIdAndCompanyId(UUID id, UUID companyId);

	Optional<DocumentJpaEntity> findByCompanyIdAndChecksumSha256(UUID companyId, String checksumSha256);

	@Query("select d.status as status, count(d) as total from DocumentJpaEntity d "
			+ "where d.companyId = :companyId group by d.status")
	List<StatusCount> countByStatus(@Param("companyId") UUID companyId);

	interface StatusCount {

		DocumentStatus getStatus();

		long getTotal();
	}

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("delete from DocumentJpaEntity d where d.id = :id and d.companyId = :companyId")
	int deleteByIdAndCompanyId(@Param("id") UUID id, @Param("companyId") UUID companyId);

	/**
	 * Reclama el PENDING más antiguo. {@code SKIP LOCKED} salta las filas que otro proceso tiene bloqueadas,
	 * así que dos reclamos simultáneos se llevan documentos distintos (o uno se queda sin nada).
	 */
	@Query(nativeQuery = true, value = """
			UPDATE document
			   SET status = 'PROCESSING',
			       attempts = attempts + 1,
			       processing_started_at = now(),
			       updated_at = now()
			 WHERE id = (SELECT id
			               FROM document
			              WHERE status = 'PENDING'
			              ORDER BY created_at
			              LIMIT 1
			                FOR UPDATE SKIP LOCKED)
			RETURNING *
			""")
	List<DocumentJpaEntity> claimNextPending();

	List<DocumentJpaEntity> findByStatusAndProcessingStartedAtBefore(DocumentStatus status, Instant olderThan);
}

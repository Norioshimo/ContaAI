package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataDocumentRepository extends JpaRepository<DocumentJpaEntity, UUID>,
		JpaSpecificationExecutor<DocumentJpaEntity> {

	Optional<DocumentJpaEntity> findByIdAndCompanyId(UUID id, UUID companyId);

	Optional<DocumentJpaEntity> findByCompanyIdAndChecksumSha256(UUID companyId, String checksumSha256);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("delete from DocumentJpaEntity d where d.id = :id and d.companyId = :companyId")
	int deleteByIdAndCompanyId(@Param("id") UUID id, @Param("companyId") UUID companyId);
}

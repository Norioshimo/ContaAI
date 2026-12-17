package xyz.orioportfolio.contaai.modules.documents.infrastructure.persistence;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataDocumentChunkRepository extends JpaRepository<DocumentChunkJpaEntity, UUID> {

	Page<DocumentChunkJpaEntity> findByCompanyIdAndDocumentId(UUID companyId, UUID documentId, Pageable pageable);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("delete from DocumentChunkJpaEntity c where c.documentId = :documentId")
	int deleteByDocumentId(@Param("documentId") UUID documentId);
}

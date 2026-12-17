package xyz.orioportfolio.contaai.modules.chat.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataConversationRepository extends JpaRepository<ConversationJpaEntity, UUID> {

	Optional<ConversationJpaEntity> findByIdAndUserIdAndCompanyId(UUID id, UUID userId, UUID companyId);

	Page<ConversationJpaEntity> findByUserIdAndCompanyId(UUID userId, UUID companyId, Pageable pageable);

	long countByCompanyId(UUID companyId);

	long countByUserIdAndCompanyId(UUID userId, UUID companyId);

	/** Borrado directo: los mensajes y las fuentes se van por el ON DELETE CASCADE de la base. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ConversationJpaEntity c where c.id = :id and c.userId = :userId and c.companyId = :companyId")
	void deleteOwned(@Param("id") UUID id, @Param("userId") UUID userId, @Param("companyId") UUID companyId);
}

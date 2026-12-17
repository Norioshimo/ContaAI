package xyz.orioportfolio.contaai.modules.auth.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataRefreshTokenRepository extends JpaRepository<RefreshTokenJpaEntity, UUID> {

	Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update RefreshTokenJpaEntity t set t.revokedAt = :now
			where t.userId = :userId and t.revokedAt is null""")
	int revokeAllByUser(@Param("userId") UUID userId, @Param("now") Instant now);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update RefreshTokenJpaEntity t set t.revokedAt = :now
			where t.userId = :userId and t.revokedAt is null and t.tokenHash <> :keptTokenHash""")
	int revokeAllByUserExcept(@Param("userId") UUID userId, @Param("keptTokenHash") String keptTokenHash,
			@Param("now") Instant now);

	/** Los usuarios de la empresa están en app_user (módulo users): se resuelve con una subconsulta SQL. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(nativeQuery = true, value = """
			UPDATE refresh_token SET revoked_at = :now
			WHERE revoked_at IS NULL
			  AND user_id IN (SELECT id FROM app_user WHERE company_id = :companyId)""")
	int revokeAllByCompany(@Param("companyId") UUID companyId, @Param("now") Instant now);
}

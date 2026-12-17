package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataUserRepository extends JpaRepository<UserJpaEntity, UUID> {

	/** Usa lower(email), igual que el índice único ux_app_user_email. */
	@Query("select u from UserJpaEntity u where lower(u.email) = lower(:email)")
	Optional<UserJpaEntity> findByEmailIgnoreCase(@Param("email") String email);
}

package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataUserRepository extends JpaRepository<UserJpaEntity, UUID>,
		JpaSpecificationExecutor<UserJpaEntity> {

	/** Usa lower(email), igual que el índice único ux_app_user_email. */
	@Query("select u from UserJpaEntity u where lower(u.email) = lower(:email)")
	Optional<UserJpaEntity> findByEmailIgnoreCase(@Param("email") String email);

	@Query("select count(u) > 0 from UserJpaEntity u where lower(u.email) = lower(:email)")
	boolean existsByEmailIgnoreCase(@Param("email") String email);

	Optional<UserJpaEntity> findByIdAndCompanyId(UUID id, UUID companyId);

	List<UserJpaEntity> findAllByCompanyIdOrderByNameAscIdAsc(UUID companyId);

	@Query("""
			select u.companyId as companyId, count(u) as total from UserJpaEntity u
			where u.companyId in :companyIds
			group by u.companyId
			""")
	List<CompanyUserCount> countByCompanyIds(@Param("companyIds") Collection<UUID> companyIds);

	interface CompanyUserCount {

		UUID getCompanyId();

		long getTotal();
	}

	@Query("select u.id as id, u.name as name from UserJpaEntity u where u.id in :ids")
	List<UserName> findNamesByIds(@Param("ids") Collection<UUID> ids);

	interface UserName {

		UUID getId();

		String getName();
	}
}

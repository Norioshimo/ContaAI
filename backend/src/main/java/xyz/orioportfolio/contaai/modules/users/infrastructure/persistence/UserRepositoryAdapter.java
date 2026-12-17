package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserSearchFilter;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@Repository
public class UserRepositoryAdapter implements UserRepository {

	private static final Sort BY_NAME = Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"));

	private final SpringDataUserRepository springDataRepository;

	UserRepositoryAdapter(SpringDataUserRepository springDataRepository) {
		this.springDataRepository = springDataRepository;
	}

	@Override
	public User save(User user) {
		return UserMapper.toDomain(springDataRepository.save(UserMapper.toJpa(user)));
	}

	@Override
	public Optional<User> findById(UUID id) {
		return springDataRepository.findById(id).map(UserMapper::toDomain);
	}

	@Override
	public Optional<User> findByEmail(String email) {
		return springDataRepository.findByEmailIgnoreCase(email).map(UserMapper::toDomain);
	}

	@Override
	public Optional<User> findByIdAndCompanyId(UUID id, UUID companyId) {
		return springDataRepository.findByIdAndCompanyId(id, companyId).map(UserMapper::toDomain);
	}

	@Override
	public boolean existsByEmail(String email) {
		return springDataRepository.existsByEmailIgnoreCase(email);
	}

	@Override
	public PageResult<User> search(UUID companyId, UserSearchFilter filter, PageQuery query) {
		Page<UserJpaEntity> page = springDataRepository.findAll(matching(companyId, filter),
				PageRequest.of(query.page(), query.size(), BY_NAME));
		return PageResult.of(page.getContent().stream().map(UserMapper::toDomain).toList(), query,
				page.getTotalElements());
	}

	@Override
	public List<User> findAllByCompanyId(UUID companyId) {
		return springDataRepository.findAllByCompanyIdOrderByNameAscIdAsc(companyId).stream()
				.map(UserMapper::toDomain).toList();
	}

	@Override
	public Map<UUID, Long> countByCompanyIds(Collection<UUID> companyIds) {
		if (companyIds.isEmpty()) {
			return Map.of();
		}
		return springDataRepository.countByCompanyIds(companyIds).stream()
				.collect(Collectors.toMap(SpringDataUserRepository.CompanyUserCount::getCompanyId,
						SpringDataUserRepository.CompanyUserCount::getTotal));
	}

	@Override
	public Map<UUID, String> findNamesByIds(Collection<UUID> ids) {
		if (ids.isEmpty()) {
			return Map.of();
		}
		return springDataRepository.findNamesByIds(ids).stream()
				.collect(Collectors.toMap(SpringDataUserRepository.UserName::getId,
						SpringDataUserRepository.UserName::getName));
	}

	/** Siempre filtra por empresa; el resto de los filtros se aplica solo si viene informado. */
	private static Specification<UserJpaEntity> matching(UUID companyId, UserSearchFilter filter) {
		UserSearchFilter criteria = filter != null ? filter : UserSearchFilter.none();
		return (root, cq, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("companyId"), companyId));
			if (criteria.q() != null && !criteria.q().isBlank()) {
				String pattern = "%" + criteria.q().strip().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.or(
						cb.like(cb.lower(root.get("name")), pattern),
						cb.like(cb.lower(root.get("email")), pattern)));
			}
			if (criteria.role() != null) {
				predicates.add(cb.equal(root.get("role"), criteria.role()));
			}
			if (criteria.status() != null) {
				predicates.add(cb.equal(root.get("status"), criteria.status()));
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}
}

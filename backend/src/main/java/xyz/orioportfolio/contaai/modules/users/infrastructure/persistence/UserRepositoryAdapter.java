package xyz.orioportfolio.contaai.modules.users.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

@Repository
public class UserRepositoryAdapter implements UserRepository {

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
}

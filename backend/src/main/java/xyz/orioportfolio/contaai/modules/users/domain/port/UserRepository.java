package xyz.orioportfolio.contaai.modules.users.domain.port;

import java.util.Optional;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;

public interface UserRepository {

	User save(User user);

	Optional<User> findById(UUID id);

	/** Busca por email sin distinguir mayúsculas. */
	Optional<User> findByEmail(String email);
}

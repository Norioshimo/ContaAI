package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.command.CreateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserEmailAlreadyExistsException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/**
 * Crea un usuario de empresa con contraseña inicial y cambio obligatorio. Lo usan el ADMIN y el módulo
 * companies (primer ADMIN de una empresa y ADMIN adicional).
 */
@Service
public class CreateUserUseCase {

	private final UserRepository userRepository;
	private final PasswordHasher passwordHasher;
	private final Clock clock;

	public CreateUserUseCase(UserRepository userRepository, PasswordHasher passwordHasher, Clock clock) {
		this.userRepository = userRepository;
		this.passwordHasher = passwordHasher;
		this.clock = clock;
	}

	@Transactional
	public UserResult execute(CreateUserCommand command) {
		String email = User.normalizeEmail(command.email());
		if (userRepository.existsByEmail(email)) {
			throw new UserEmailAlreadyExistsException(email);
		}
		User user = User.create(command.companyId(), command.name(), email,
				passwordHasher.hash(command.initialPassword()), UserRole.valueOf(command.role()), clock.instant());
		return UserResult.from(userRepository.save(user));
	}
}

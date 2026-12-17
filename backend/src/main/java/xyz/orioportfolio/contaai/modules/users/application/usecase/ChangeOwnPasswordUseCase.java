package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/** El usuario cambia su propia contraseña; deja de estar obligado a cambiarla. */
@Service
public class ChangeOwnPasswordUseCase {

	private final UserRepository userRepository;
	private final PasswordHasher passwordHasher;
	private final Clock clock;

	public ChangeOwnPasswordUseCase(UserRepository userRepository, PasswordHasher passwordHasher, Clock clock) {
		this.userRepository = userRepository;
		this.passwordHasher = passwordHasher;
		this.clock = clock;
	}

	@Transactional
	public void execute(UUID userId, String currentPassword, String newPassword) {
		User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
		boolean currentOk = passwordHasher.matches(currentPassword, user.passwordHash());
		boolean reused = passwordHasher.matches(newPassword, user.passwordHash());
		user.changePassword(currentOk, reused, passwordHasher.hash(newPassword), clock.instant());
		userRepository.save(user);
	}
}

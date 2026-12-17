package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.usecase.RevokeUserSessionsUseCase;
import xyz.orioportfolio.contaai.modules.users.application.command.ResetUserPasswordCommand;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/**
 * El ADMIN fija una contraseña nueva para un usuario de su empresa: el usuario debe cambiarla en el
 * próximo login y se cierran todas sus sesiones.
 */
@Service
public class ResetUserPasswordUseCase {

	private final UserRepository userRepository;
	private final PasswordHasher passwordHasher;
	private final RevokeUserSessionsUseCase revokeUserSessions;
	private final Clock clock;

	public ResetUserPasswordUseCase(UserRepository userRepository, PasswordHasher passwordHasher,
			RevokeUserSessionsUseCase revokeUserSessions, Clock clock) {
		this.userRepository = userRepository;
		this.passwordHasher = passwordHasher;
		this.revokeUserSessions = revokeUserSessions;
		this.clock = clock;
	}

	@Transactional
	public void execute(ResetUserPasswordCommand command) {
		User user = userRepository.findByIdAndCompanyId(command.userId(), command.companyId())
				.orElseThrow(() -> new UserNotFoundException(command.userId()));
		user.resetPassword(passwordHasher.hash(command.newPassword()), clock.instant());
		userRepository.save(user);
		revokeUserSessions.execute(user.id());
	}
}

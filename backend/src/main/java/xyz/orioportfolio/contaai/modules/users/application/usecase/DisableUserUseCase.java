package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.usecase.RevokeUserSessionsUseCase;
import xyz.orioportfolio.contaai.modules.users.application.command.DisableUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/** Deshabilita un usuario de la empresa y cierra todas sus sesiones. */
@Service
public class DisableUserUseCase {

	private final UserRepository userRepository;
	private final RevokeUserSessionsUseCase revokeUserSessions;
	private final Clock clock;

	public DisableUserUseCase(UserRepository userRepository, RevokeUserSessionsUseCase revokeUserSessions,
			Clock clock) {
		this.userRepository = userRepository;
		this.revokeUserSessions = revokeUserSessions;
		this.clock = clock;
	}

	@Transactional
	public UserResult execute(DisableUserCommand command) {
		User user = userRepository.findByIdAndCompanyId(command.userId(), command.companyId())
				.orElseThrow(() -> new UserNotFoundException(command.userId()));
		user.disable(command.actorId(), clock.instant());
		User saved = userRepository.save(user);
		revokeUserSessions.execute(user.id());
		return UserResult.from(saved);
	}
}

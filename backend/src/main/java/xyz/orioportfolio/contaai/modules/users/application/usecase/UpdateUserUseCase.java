package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.command.UpdateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/** Edita el nombre y/o el rol de un usuario de la empresa. */
@Service
public class UpdateUserUseCase {

	private final UserRepository userRepository;
	private final Clock clock;

	public UpdateUserUseCase(UserRepository userRepository, Clock clock) {
		this.userRepository = userRepository;
		this.clock = clock;
	}

	@Transactional
	public UserResult execute(UpdateUserCommand command) {
		User user = userRepository.findByIdAndCompanyId(command.userId(), command.companyId())
				.orElseThrow(() -> new UserNotFoundException(command.userId()));
		Instant now = clock.instant();
		if (command.name() != null) {
			user.rename(command.name(), now);
		}
		if (command.role() != null) {
			user.changeRole(UserRole.valueOf(command.role()), command.actorId(), now);
		}
		return UserResult.from(userRepository.save(user));
	}
}

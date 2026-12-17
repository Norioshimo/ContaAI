package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.query.UserRef;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.model.User;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/** Vuelve a habilitar un usuario de la empresa. */
@Service
public class EnableUserUseCase {

	private final UserRepository userRepository;
	private final Clock clock;

	public EnableUserUseCase(UserRepository userRepository, Clock clock) {
		this.userRepository = userRepository;
		this.clock = clock;
	}

	@Transactional
	public UserResult execute(UserRef ref) {
		User user = userRepository.findByIdAndCompanyId(ref.userId(), ref.companyId())
				.orElseThrow(() -> new UserNotFoundException(ref.userId()));
		user.enable(clock.instant());
		return UserResult.from(userRepository.save(user));
	}
}

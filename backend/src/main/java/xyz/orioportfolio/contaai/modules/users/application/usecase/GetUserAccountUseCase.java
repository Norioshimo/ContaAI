package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

@Service
public class GetUserAccountUseCase {

	private final UserRepository userRepository;

	public GetUserAccountUseCase(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public UserAccountResult execute(UUID userId) {
		return userRepository.findById(userId)
				.map(UserAccountResult::from)
				.orElseThrow(() -> new UserNotFoundException(userId));
	}
}

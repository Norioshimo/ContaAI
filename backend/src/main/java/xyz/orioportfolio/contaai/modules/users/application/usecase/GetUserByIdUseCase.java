package xyz.orioportfolio.contaai.modules.users.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.query.UserRef;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/** Usuario de la empresa; si es de otra empresa responde como inexistente. */
@Service
public class GetUserByIdUseCase {

	private final UserRepository userRepository;

	public GetUserByIdUseCase(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public UserResult execute(UserRef ref) {
		return userRepository.findByIdAndCompanyId(ref.userId(), ref.companyId())
				.map(UserResult::from)
				.orElseThrow(() -> new UserNotFoundException(ref.userId()));
	}
}

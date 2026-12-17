package xyz.orioportfolio.contaai.modules.users.application.usecase;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;

/** Todos los usuarios de una empresa, ordenados por nombre. Lo usa el módulo companies (SUPER_ADMIN). */
@Service
public class ListCompanyUsersUseCase {

	private final UserRepository userRepository;

	public ListCompanyUsersUseCase(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public List<UserResult> execute(UUID companyId) {
		return userRepository.findAllByCompanyId(companyId).stream().map(UserResult::from).toList();
	}
}

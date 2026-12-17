package xyz.orioportfolio.contaai.modules.users.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.users.application.query.ListUsersQuery;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserRepository;
import xyz.orioportfolio.contaai.modules.users.domain.port.UserSearchFilter;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Página de usuarios de la empresa, con filtros opcionales por texto, rol y estado. */
@Service
public class ListUsersUseCase {

	private final UserRepository userRepository;

	public ListUsersUseCase(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public PageResult<UserResult> execute(ListUsersQuery query) {
		UserSearchFilter filter = new UserSearchFilter(query.q(),
				query.role() != null ? UserRole.valueOf(query.role()) : null,
				query.status() != null ? UserStatus.valueOf(query.status()) : null);
		return userRepository.search(query.companyId(), filter, query.page()).map(UserResult::from);
	}
}

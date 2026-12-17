package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.result.SessionUserResult;
import xyz.orioportfolio.contaai.modules.auth.application.service.SessionIssuer;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserAccountUseCase;

/** Datos del usuario autenticado, con el nombre de su empresa. */
@Service
public class GetSessionUserUseCase {

	private final GetUserAccountUseCase getUserAccount;
	private final SessionIssuer sessionIssuer;

	public GetSessionUserUseCase(GetUserAccountUseCase getUserAccount, SessionIssuer sessionIssuer) {
		this.getUserAccount = getUserAccount;
		this.sessionIssuer = sessionIssuer;
	}

	@Transactional(readOnly = true)
	public SessionUserResult execute(UUID userId) {
		return sessionIssuer.describe(getUserAccount.execute(userId));
	}
}

package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.command.LoginCommand;
import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;
import xyz.orioportfolio.contaai.modules.auth.application.result.SessionUserResult;
import xyz.orioportfolio.contaai.modules.auth.application.service.SessionIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.exception.InvalidCredentialsException;
import xyz.orioportfolio.contaai.modules.users.application.usecase.VerifyCredentialsUseCase;

/**
 * Abre una sesión con email y contraseña. Cualquier fallo (email, contraseña, usuario deshabilitado
 * o empresa suspendida) lanza la misma {@link InvalidCredentialsException}.
 */
@Service
public class LoginUseCase {

	private final VerifyCredentialsUseCase verifyCredentials;
	private final SessionIssuer sessionIssuer;
	private final Clock clock;

	public LoginUseCase(VerifyCredentialsUseCase verifyCredentials, SessionIssuer sessionIssuer, Clock clock) {
		this.verifyCredentials = verifyCredentials;
		this.sessionIssuer = sessionIssuer;
		this.clock = clock;
	}

	@Transactional
	public AuthResult execute(LoginCommand command) {
		SessionUserResult user = verifyCredentials.execute(command.email(), command.password())
				.flatMap(sessionIssuer::activeSessionUser)
				.orElseThrow(InvalidCredentialsException::new);
		return sessionIssuer.open(user, clock.instant());
	}
}

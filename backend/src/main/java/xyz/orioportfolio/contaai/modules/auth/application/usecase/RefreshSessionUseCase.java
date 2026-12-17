package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.command.RefreshSessionCommand;
import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;
import xyz.orioportfolio.contaai.modules.auth.application.result.SessionUserResult;
import xyz.orioportfolio.contaai.modules.auth.application.service.SessionIssuer;
import xyz.orioportfolio.contaai.modules.auth.domain.exception.InvalidRefreshTokenException;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserAccountUseCase;

/** Renueva la sesión con rotación: el refresh token usado queda revocado y se emite uno nuevo. */
@Service
public class RefreshSessionUseCase {

	private final RefreshTokenRepository refreshTokenRepository;
	private final GetUserAccountUseCase getUserAccount;
	private final SessionIssuer sessionIssuer;
	private final Clock clock;

	public RefreshSessionUseCase(RefreshTokenRepository refreshTokenRepository, GetUserAccountUseCase getUserAccount,
			SessionIssuer sessionIssuer, Clock clock) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.getUserAccount = getUserAccount;
		this.sessionIssuer = sessionIssuer;
		this.clock = clock;
	}

	@Transactional
	public AuthResult execute(RefreshSessionCommand command) {
		if (command.refreshToken() == null || command.refreshToken().isBlank()) {
			throw new InvalidRefreshTokenException();
		}
		Instant now = clock.instant();
		RefreshToken token = refreshTokenRepository.findByHash(RefreshToken.hash(command.refreshToken()))
				.filter(found -> found.isUsable(now))
				.orElseThrow(InvalidRefreshTokenException::new);
		SessionUserResult user = sessionIssuer.activeSessionUser(getUserAccount.execute(token.userId()))
				.orElseThrow(InvalidRefreshTokenException::new);

		token.revoke(now);
		refreshTokenRepository.save(token);
		return sessionIssuer.open(user, now);
	}
}

package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.command.LogoutCommand;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;

/** Cierra la sesión: revoca el refresh token si existe. Nunca falla. */
@Service
public class LogoutUseCase {

	private final RefreshTokenRepository refreshTokenRepository;
	private final Clock clock;

	public LogoutUseCase(RefreshTokenRepository refreshTokenRepository, Clock clock) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.clock = clock;
	}

	@Transactional
	public void execute(LogoutCommand command) {
		if (command.refreshToken() == null || command.refreshToken().isBlank()) {
			return;
		}
		refreshTokenRepository.findByHash(RefreshToken.hash(command.refreshToken())).ifPresent(token -> {
			token.revoke(clock.instant());
			refreshTokenRepository.save(token);
		});
	}
}

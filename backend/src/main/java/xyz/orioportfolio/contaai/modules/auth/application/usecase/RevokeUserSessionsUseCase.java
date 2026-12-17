package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;

/** Cierra todas las sesiones de un usuario (p. ej. al deshabilitarlo; lo usa SPEC 03). */
@Service
public class RevokeUserSessionsUseCase {

	private final RefreshTokenRepository refreshTokenRepository;
	private final Clock clock;

	public RevokeUserSessionsUseCase(RefreshTokenRepository refreshTokenRepository, Clock clock) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.clock = clock;
	}

	@Transactional
	public void execute(UUID userId) {
		refreshTokenRepository.revokeAllByUser(userId, clock.instant());
	}
}

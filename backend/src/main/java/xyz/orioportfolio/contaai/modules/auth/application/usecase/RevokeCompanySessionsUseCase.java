package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;

/** Cierra las sesiones de todos los usuarios de una empresa (p. ej. al suspenderla; lo usa SPEC 03). */
@Service
public class RevokeCompanySessionsUseCase {

	private final RefreshTokenRepository refreshTokenRepository;
	private final Clock clock;

	public RevokeCompanySessionsUseCase(RefreshTokenRepository refreshTokenRepository, Clock clock) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.clock = clock;
	}

	@Transactional
	public void execute(UUID companyId) {
		refreshTokenRepository.revokeAllByCompany(companyId, clock.instant());
	}
}

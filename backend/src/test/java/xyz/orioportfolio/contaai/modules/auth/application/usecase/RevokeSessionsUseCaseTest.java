package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.CLOCK;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.NOW;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;

class RevokeSessionsUseCaseTest {

	private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);

	@Test
	void revokeUserSessions_revocaLosTokensDelUsuario() {
		UUID userId = UUID.randomUUID();

		new RevokeUserSessionsUseCase(refreshTokenRepository, CLOCK).execute(userId);

		verify(refreshTokenRepository).revokeAllByUser(userId, NOW);
	}

	@Test
	void revokeCompanySessions_revocaLosTokensDeLaEmpresa() {
		UUID companyId = UUID.randomUUID();

		new RevokeCompanySessionsUseCase(refreshTokenRepository, CLOCK).execute(companyId);

		verify(refreshTokenRepository).revokeAllByCompany(companyId, NOW);
	}
}

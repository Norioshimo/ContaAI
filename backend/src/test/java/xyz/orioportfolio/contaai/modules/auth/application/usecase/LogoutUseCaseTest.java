package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.CLOCK;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.NOW;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.auth.application.command.LogoutCommand;
import xyz.orioportfolio.contaai.modules.auth.domain.model.IssuedRefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;

class LogoutUseCaseTest {

	private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
	private final LogoutUseCase useCase = new LogoutUseCase(refreshTokenRepository, CLOCK);

	@Test
	void tokenExistente_loRevoca() {
		IssuedRefreshToken issued = RefreshToken.issue(UUID.randomUUID(), Duration.ofDays(7), NOW);
		when(refreshTokenRepository.findByHash(issued.token().tokenHash())).thenReturn(Optional.of(issued.token()));

		useCase.execute(new LogoutCommand(issued.value()));

		assertThat(issued.token().revokedAt()).isEqualTo(NOW);
		verify(refreshTokenRepository).save(issued.token());
	}

	@Test
	void tokenDesconocido_noHaceNada() {
		when(refreshTokenRepository.findByHash(any())).thenReturn(Optional.empty());

		useCase.execute(new LogoutCommand("desconocido"));

		verify(refreshTokenRepository, never()).save(any());
	}

	@Test
	void sinToken_noHaceNada() {
		useCase.execute(new LogoutCommand(null));

		verifyNoInteractions(refreshTokenRepository);
	}
}

package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.CLOCK;
import static xyz.orioportfolio.contaai.modules.auth.AuthFixtures.NOW;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.auth.application.command.ChangePasswordCommand;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ChangeOwnPasswordUseCase;
import xyz.orioportfolio.contaai.modules.users.domain.exception.InvalidCurrentPasswordException;

class ChangePasswordUseCaseTest {

	private final ChangeOwnPasswordUseCase changeOwnPassword = mock(ChangeOwnPasswordUseCase.class);
	private final RefreshTokenRepository refreshTokenRepository = mock(RefreshTokenRepository.class);
	private final ChangePasswordUseCase useCase = new ChangePasswordUseCase(changeOwnPassword, refreshTokenRepository,
			CLOCK);
	private final UUID userId = UUID.randomUUID();

	@Test
	void conSesionActual_cambiaLaContrasenaYRevocaLasDemas() {
		useCase.execute(new ChangePasswordCommand(userId, "vieja123", "nueva123", "token-actual"));

		verify(changeOwnPassword).execute(userId, "vieja123", "nueva123");
		verify(refreshTokenRepository).revokeAllByUserExcept(userId, RefreshToken.hash("token-actual"), NOW);
	}

	@Test
	void sinSesionActual_revocaTodas() {
		useCase.execute(new ChangePasswordCommand(userId, "vieja123", "nueva123", null));

		verify(refreshTokenRepository).revokeAllByUser(userId, NOW);
	}

	@Test
	void siFallaElCambio_noRevocaNada() {
		doThrow(new InvalidCurrentPasswordException()).when(changeOwnPassword).execute(userId, "otra", "nueva123");

		assertThatThrownBy(() -> useCase.execute(new ChangePasswordCommand(userId, "otra", "nueva123", "t")))
				.isInstanceOf(InvalidCurrentPasswordException.class);
		verifyNoInteractions(refreshTokenRepository);
	}
}

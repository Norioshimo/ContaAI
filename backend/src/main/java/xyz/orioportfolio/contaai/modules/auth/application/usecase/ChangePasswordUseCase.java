package xyz.orioportfolio.contaai.modules.auth.application.usecase;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.auth.application.command.ChangePasswordCommand;
import xyz.orioportfolio.contaai.modules.auth.domain.model.RefreshToken;
import xyz.orioportfolio.contaai.modules.auth.domain.port.RefreshTokenRepository;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ChangeOwnPasswordUseCase;

/**
 * Cambia la contraseña del usuario autenticado y cierra sus demás sesiones. La sesión actual
 * (la del refresh token de la petición) se conserva para poder renovar el access token sin {@code pwd}.
 */
@Service
public class ChangePasswordUseCase {

	private final ChangeOwnPasswordUseCase changeOwnPassword;
	private final RefreshTokenRepository refreshTokenRepository;
	private final Clock clock;

	public ChangePasswordUseCase(ChangeOwnPasswordUseCase changeOwnPassword,
			RefreshTokenRepository refreshTokenRepository, Clock clock) {
		this.changeOwnPassword = changeOwnPassword;
		this.refreshTokenRepository = refreshTokenRepository;
		this.clock = clock;
	}

	@Transactional
	public void execute(ChangePasswordCommand command) {
		changeOwnPassword.execute(command.userId(), command.currentPassword(), command.newPassword());

		Instant now = clock.instant();
		String current = command.currentRefreshToken();
		if (current == null || current.isBlank()) {
			refreshTokenRepository.revokeAllByUser(command.userId(), now);
		}
		else {
			refreshTokenRepository.revokeAllByUserExcept(command.userId(), RefreshToken.hash(current), now);
		}
	}
}

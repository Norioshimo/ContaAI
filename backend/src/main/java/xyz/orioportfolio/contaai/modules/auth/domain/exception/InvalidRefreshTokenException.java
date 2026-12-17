package xyz.orioportfolio.contaai.modules.auth.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.UnauthorizedException;

/** Refresh token ausente, desconocido, revocado o vencido, o usuario/empresa ya inactivos. */
public class InvalidRefreshTokenException extends UnauthorizedException {

	public InvalidRefreshTokenException() {
		super("INVALID_REFRESH_TOKEN", "La sesión no es válida o expiró. Inicie sesión nuevamente.");
	}
}

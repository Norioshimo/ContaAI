package xyz.orioportfolio.contaai.modules.auth.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.UnauthorizedException;

/**
 * Login rechazado. El mensaje es siempre el mismo (email inexistente, contraseña incorrecta,
 * usuario deshabilitado o empresa suspendida) para no revelar qué falló.
 */
public class InvalidCredentialsException extends UnauthorizedException {

	public InvalidCredentialsException() {
		super("INVALID_CREDENTIALS", "Credenciales inválidas");
	}
}

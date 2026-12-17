package xyz.orioportfolio.contaai.modules.users.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.DomainException;

public class PasswordReuseException extends DomainException {

	public PasswordReuseException() {
		super("PASSWORD_REUSED", "La nueva contraseña debe ser distinta de la actual.");
	}
}

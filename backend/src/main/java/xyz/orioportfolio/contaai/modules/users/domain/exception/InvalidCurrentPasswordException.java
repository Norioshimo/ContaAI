package xyz.orioportfolio.contaai.modules.users.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.DomainException;

public class InvalidCurrentPasswordException extends DomainException {

	public InvalidCurrentPasswordException() {
		super("INVALID_CURRENT_PASSWORD", "La contraseña actual no es correcta.");
	}
}

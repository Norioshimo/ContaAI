package xyz.orioportfolio.contaai.modules.users.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.ConflictException;

public class UserEmailAlreadyExistsException extends ConflictException {

	public UserEmailAlreadyExistsException(String email) {
		super("USER_EMAIL_ALREADY_EXISTS", "Ya existe un usuario con el email " + email + ".");
	}
}

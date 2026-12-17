package xyz.orioportfolio.contaai.modules.users.domain.exception;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.exception.NotFoundException;

public class UserNotFoundException extends NotFoundException {

	public UserNotFoundException(UUID id) {
		super("USER_NOT_FOUND", "No existe el usuario " + id + ".");
	}
}

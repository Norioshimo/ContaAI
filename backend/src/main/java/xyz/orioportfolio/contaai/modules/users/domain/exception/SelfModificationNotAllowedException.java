package xyz.orioportfolio.contaai.modules.users.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.ConflictException;

/** Un ADMIN intentó cambiar su propio rol o deshabilitarse. */
public class SelfModificationNotAllowedException extends ConflictException {

	public SelfModificationNotAllowedException() {
		super("USER_SELF_MODIFICATION", "No puede cambiar su propio rol ni deshabilitarse.");
	}
}

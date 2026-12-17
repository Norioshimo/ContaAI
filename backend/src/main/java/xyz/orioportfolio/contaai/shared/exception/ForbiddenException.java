package xyz.orioportfolio.contaai.shared.exception;

/** El usuario no tiene permiso sobre el recurso. Responde 403. */
public class ForbiddenException extends DomainException {

	public ForbiddenException(String code, String message) {
		super(code, message);
	}
}

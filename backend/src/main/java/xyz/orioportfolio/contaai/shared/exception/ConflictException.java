package xyz.orioportfolio.contaai.shared.exception;

/** La operación choca con el estado actual (p. ej. un duplicado). Responde 409. */
public class ConflictException extends DomainException {

	public ConflictException(String code, String message) {
		super(code, message);
	}
}

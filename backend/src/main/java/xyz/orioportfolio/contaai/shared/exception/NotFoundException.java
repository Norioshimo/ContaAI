package xyz.orioportfolio.contaai.shared.exception;

/** El recurso pedido no existe. Responde 404. */
public class NotFoundException extends DomainException {

	public NotFoundException(String code, String message) {
		super(code, message);
	}
}

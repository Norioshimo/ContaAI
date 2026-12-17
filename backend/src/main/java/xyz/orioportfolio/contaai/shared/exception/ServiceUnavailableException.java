package xyz.orioportfolio.contaai.shared.exception;

/** Falla un servicio externo del que depende la operación (p. ej. el modelo de IA). Responde 503. */
public class ServiceUnavailableException extends DomainException {

	public ServiceUnavailableException(String code, String message, Throwable cause) {
		super(code, message);
		if (cause != null) {
			initCause(cause);
		}
	}
}

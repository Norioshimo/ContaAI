package xyz.orioportfolio.contaai.shared.exception;

/** Falta autenticación o no es válida (credenciales, token o sesión). Responde 401. */
public class UnauthorizedException extends DomainException {

	public UnauthorizedException(String code, String message) {
		super(code, message);
	}
}

package xyz.orioportfolio.contaai.shared.exception;

/**
 * Error de una regla de negocio. Java puro (sin Spring) porque la lanza el dominio.
 * El {@code code} es estable (p. ej. COMPANY_ALREADY_EXISTS) y el frontend decide por él.
 * Usada directamente responde 422; sus subclases definen otros status.
 */
public class DomainException extends RuntimeException {

	private final String code;

	public DomainException(String code, String message) {
		super(message);
		this.code = code;
	}

	public String getCode() {
		return code;
	}
}

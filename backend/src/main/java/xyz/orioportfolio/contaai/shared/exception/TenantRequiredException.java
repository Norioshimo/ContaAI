package xyz.orioportfolio.contaai.shared.exception;

/** Endpoint de empresa llamado por un usuario sin empresa (el SUPER_ADMIN). Responde 403. */
public class TenantRequiredException extends ForbiddenException {

	public static final String CODE = "TENANT_REQUIRED";

	public TenantRequiredException() {
		super(CODE, "Esta operación requiere un usuario de una empresa.");
	}
}

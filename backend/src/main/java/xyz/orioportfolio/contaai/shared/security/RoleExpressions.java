package xyz.orioportfolio.contaai.shared.security;

/**
 * Expresiones de {@code @PreAuthorize} de la matriz de permisos (docs/architecture/permisos.md).
 *
 * <p>En los endpoints de empresa el SUPER_ADMIN pasa {@code @PreAuthorize} a propósito: lo rechaza
 * {@link TenantContext#requireCompanyId()} con 403 {@code TENANT_REQUIRED}, que le dice al cliente que
 * el endpoint es de empresa. Los roles de empresa sin permiso reciben 403 {@code FORBIDDEN}.
 */
public final class RoleExpressions {

	/** Administración de la plataforma ({@code /api/v1/admin/**}). */
	public static final String SUPER_ADMIN = "hasRole('SUPER_ADMIN')";

	/** Cualquier miembro de la empresa (ADMIN, MANAGER, USER). */
	public static final String COMPANY_MEMBER = "hasAnyRole('ADMIN', 'MANAGER', 'USER', 'SUPER_ADMIN')";

	/** Solo el ADMIN de la empresa. */
	public static final String COMPANY_ADMIN = "hasAnyRole('ADMIN', 'SUPER_ADMIN')";

	/** ADMIN o MANAGER de la empresa (p. ej. cargar y eliminar documentos). */
	public static final String COMPANY_MANAGER = "hasAnyRole('ADMIN', 'MANAGER', 'SUPER_ADMIN')";

	private RoleExpressions() {
	}
}

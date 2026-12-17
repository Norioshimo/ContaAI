package xyz.orioportfolio.contaai.shared.security;

import java.util.UUID;

import org.springframework.stereotype.Component;

import xyz.orioportfolio.contaai.shared.exception.TenantRequiredException;

/**
 * Empresa del usuario autenticado, tomada siempre del JWT (nunca del body ni de la URL).
 * La usan solo los controllers: el {@code companyId} viaja al caso de uso dentro del Command/Query.
 */
@Component
public class TenantContext {

	static final String SUPER_ADMIN = "SUPER_ADMIN";

	private final CurrentUserProvider currentUserProvider;

	public TenantContext(CurrentUserProvider currentUserProvider) {
		this.currentUserProvider = currentUserProvider;
	}

	/** {@code companyId} del usuario; lanza {@link TenantRequiredException} si es el SUPER_ADMIN. */
	public UUID requireCompanyId() {
		CurrentUser user = currentUserProvider.get();
		if (SUPER_ADMIN.equals(user.role()) || user.companyId() == null) {
			throw new TenantRequiredException();
		}
		return user.companyId();
	}
}

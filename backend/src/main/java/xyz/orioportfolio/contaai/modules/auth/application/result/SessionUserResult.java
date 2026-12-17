package xyz.orioportfolio.contaai.modules.auth.application.result;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.companies.application.result.CompanyResult;
import xyz.orioportfolio.contaai.modules.users.application.result.UserAccountResult;

/** Usuario de la sesión. {@code companyId} y {@code companyName} son null para el SUPER_ADMIN. */
public record SessionUserResult(UUID id, String name, String email, String role, UUID companyId,
		String companyName, boolean mustChangePassword) {

	/** @param company empresa del usuario, o null si no tiene */
	public static SessionUserResult of(UserAccountResult account, CompanyResult company) {
		return new SessionUserResult(account.id(), account.name(), account.email(), account.role(),
				account.companyId(), company != null ? company.name() : null, account.mustChangePassword());
	}
}

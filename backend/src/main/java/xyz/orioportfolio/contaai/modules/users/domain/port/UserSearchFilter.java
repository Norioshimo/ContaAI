package xyz.orioportfolio.contaai.modules.users.domain.port;

import xyz.orioportfolio.contaai.modules.users.domain.model.UserRole;
import xyz.orioportfolio.contaai.modules.users.domain.model.UserStatus;

/**
 * Filtros opcionales del listado de usuarios de una empresa; null significa "sin filtro".
 *
 * @param q texto a buscar en nombre o email (sin distinguir mayúsculas)
 */
public record UserSearchFilter(String q, UserRole role, UserStatus status) {

	public static UserSearchFilter none() {
		return new UserSearchFilter(null, null, null);
	}
}

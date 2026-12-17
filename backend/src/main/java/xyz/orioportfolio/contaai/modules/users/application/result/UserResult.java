package xyz.orioportfolio.contaai.modules.users.application.result;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;

/**
 * Usuario de una empresa visto desde la gestión (ADMIN o SUPER_ADMIN). Rol y estado van como texto
 * para que otros módulos no dependan del dominio de users.
 */
public record UserResult(UUID id, UUID companyId, String name, String email, String role, String status,
		boolean mustChangePassword, Instant createdAt) {

	public static UserResult from(User user) {
		return new UserResult(user.id(), user.companyId(), user.name(), user.email(), user.role().name(),
				user.status().name(), user.mustChangePassword(), user.createdAt());
	}
}

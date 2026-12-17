package xyz.orioportfolio.contaai.modules.users.application.result;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.domain.model.User;

/** Vista de la cuenta de un usuario para otros módulos (p. ej. auth), sin el hash de la contraseña. */
public record UserAccountResult(UUID id, UUID companyId, String name, String email, String role, boolean active,
		boolean mustChangePassword) {

	public static UserAccountResult from(User user) {
		return new UserAccountResult(user.id(), user.companyId(), user.name(), user.email(), user.role().name(),
				user.isActive(), user.mustChangePassword());
	}
}

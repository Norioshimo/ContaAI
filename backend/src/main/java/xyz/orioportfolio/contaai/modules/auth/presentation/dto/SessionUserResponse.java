package xyz.orioportfolio.contaai.modules.auth.presentation.dto;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.auth.application.result.SessionUserResult;

/** Usuario de la sesión. {@code companyId} y {@code companyName} son null para el SUPER_ADMIN. */
public record SessionUserResponse(UUID id, String name, String email, String role, UUID companyId,
		String companyName, boolean mustChangePassword) {

	public static SessionUserResponse from(SessionUserResult user) {
		return new SessionUserResponse(user.id(), user.name(), user.email(), user.role(), user.companyId(),
				user.companyName(), user.mustChangePassword());
	}
}

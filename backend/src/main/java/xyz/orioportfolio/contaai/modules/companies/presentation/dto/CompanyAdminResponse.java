package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;

/**
 * ADMIN creado por el SUPER_ADMIN. Mismo formato que {@code UserResponse} del módulo users; es una
 * clase propia porque un módulo no puede usar la presentation de otro (y así OpenAPI no mezcla los
 * dos esquemas con el mismo nombre).
 */
public record CompanyAdminResponse(UUID id, String name, String email, String role, String status,
		boolean mustChangePassword, Instant createdAt) {

	public static CompanyAdminResponse from(UserResult result) {
		return new CompanyAdminResponse(result.id(), result.name(), result.email(), result.role(), result.status(),
				result.mustChangePassword(), result.createdAt());
	}
}

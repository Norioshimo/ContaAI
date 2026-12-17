package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;

/** Usuario de una empresa en el listado del SUPER_ADMIN. */
public record UserSummaryResponse(UUID id, String name, String email, String role, String status) {

	public static UserSummaryResponse from(UserResult result) {
		return new UserSummaryResponse(result.id(), result.name(), result.email(), result.role(), result.status());
	}
}

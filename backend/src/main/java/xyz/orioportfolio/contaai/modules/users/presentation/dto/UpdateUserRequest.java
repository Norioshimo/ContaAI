package xyz.orioportfolio.contaai.modules.users.presentation.dto;

import java.util.UUID;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.users.application.command.UpdateUserCommand;

/** Edición parcial: los campos ausentes no se cambian. */
public record UpdateUserRequest(
		@Size(max = 150) @Pattern(regexp = UserRequestRules.NOT_BLANK, message = UserRequestRules.NOT_BLANK_MESSAGE)
		String name,
		@Pattern(regexp = UserRequestRules.ROLE, message = UserRequestRules.ROLE_MESSAGE) String role) {

	public UpdateUserCommand toCommand(UUID companyId, UUID userId, UUID actorId) {
		return new UpdateUserCommand(companyId, userId, actorId, name, role);
	}
}

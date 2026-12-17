package xyz.orioportfolio.contaai.modules.users.presentation.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.users.application.command.ResetUserPasswordCommand;

public record ResetPasswordRequest(
		@NotBlank
		@Size(min = 8, max = 100)
		@Pattern(regexp = UserRequestRules.PASSWORD, message = UserRequestRules.PASSWORD_MESSAGE)
		String newPassword) {

	public ResetUserPasswordCommand toCommand(UUID companyId, UUID userId) {
		return new ResetUserPasswordCommand(companyId, userId, newPassword);
	}
}

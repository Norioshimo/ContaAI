package xyz.orioportfolio.contaai.modules.auth.presentation.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.auth.application.command.ChangePasswordCommand;

public record ChangePasswordRequest(
		@NotBlank @Size(max = 100) String currentPassword,
		@NotBlank
		@Size(min = 8, max = 100)
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "debe contener al menos una letra y un número")
		String newPassword) {

	public ChangePasswordCommand toCommand(UUID userId, String currentRefreshToken) {
		return new ChangePasswordCommand(userId, currentPassword, newPassword, currentRefreshToken);
	}
}

package xyz.orioportfolio.contaai.modules.auth.presentation.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.auth.application.command.LoginCommand;

public record LoginRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(max = 100) String password) {

	public LoginCommand toCommand() {
		return new LoginCommand(email.trim(), password);
	}
}

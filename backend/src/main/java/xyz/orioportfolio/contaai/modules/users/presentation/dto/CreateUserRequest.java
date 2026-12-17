package xyz.orioportfolio.contaai.modules.users.presentation.dto;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.users.application.command.CreateUserCommand;

/** Alta de un usuario de la empresa propia. No tiene companyId: sale del JWT. */
public record CreateUserRequest(
		@NotBlank @Size(max = 150) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotNull @Pattern(regexp = UserRequestRules.ROLE, message = UserRequestRules.ROLE_MESSAGE) String role,
		@NotBlank
		@Size(min = 8, max = 100)
		@Pattern(regexp = UserRequestRules.PASSWORD, message = UserRequestRules.PASSWORD_MESSAGE)
		String initialPassword) {

	public CreateUserCommand toCommand(UUID companyId) {
		return new CreateUserCommand(companyId, name, email, role, initialPassword);
	}
}

package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyAdminCommand;

/** ADMIN de una empresa: el primero (dentro de {@link CreateCompanyRequest}) o uno adicional. */
public record CreateAdminRequest(
		@NotBlank @Size(max = 150) String name,
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank
		@Size(min = 8, max = 100)
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "debe contener al menos una letra y un número")
		String initialPassword) {

	public CreateCompanyAdminCommand toCommand(UUID companyId) {
		return new CreateCompanyAdminCommand(companyId, name, email, initialPassword);
	}
}

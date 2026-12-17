package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyCommand;

/** Alta de una empresa con su primer ADMIN en una sola llamada. */
public record CreateCompanyRequest(
		@NotBlank @Size(max = 150) String name,
		@Size(max = 200) String legalName,
		@Size(max = 30) String taxIdentifier,
		@NotNull @Valid CreateAdminRequest admin) {

	public CreateCompanyCommand toCommand() {
		return new CreateCompanyCommand(name, legalName, taxIdentifier, admin.name(), admin.email(),
				admin.initialPassword());
	}
}

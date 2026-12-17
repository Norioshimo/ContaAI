package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import java.util.UUID;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.companies.application.command.UpdateCompanyCommand;

/** Edición parcial (SUPER_ADMIN): los campos ausentes no se cambian. */
public record UpdateCompanyRequest(
		@Size(max = 150) @Pattern(regexp = "(?s).*\\S.*", message = "no debe estar en blanco") String name,
		@Size(max = 200) String legalName,
		@Size(max = 30) String taxIdentifier) {

	public UpdateCompanyCommand toCommand(UUID companyId) {
		return new UpdateCompanyCommand(companyId, name, legalName, taxIdentifier);
	}
}

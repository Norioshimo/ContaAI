package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import java.util.UUID;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import xyz.orioportfolio.contaai.modules.companies.application.command.UpdateCompanyCommand;

/** Edición parcial de la empresa propia (ADMIN). El identificador fiscal solo lo cambia el SUPER_ADMIN. */
public record UpdateOwnCompanyRequest(
		@Size(max = 150) @Pattern(regexp = "(?s).*\\S.*", message = "no debe estar en blanco") String name,
		@Size(max = 200) String legalName) {

	public UpdateCompanyCommand toCommand(UUID companyId) {
		return new UpdateCompanyCommand(companyId, name, legalName, null);
	}
}

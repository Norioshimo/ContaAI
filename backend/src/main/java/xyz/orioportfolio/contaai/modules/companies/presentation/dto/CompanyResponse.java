package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.result.CompanyResult;

/** Empresa vista por sus propios miembros. */
public record CompanyResponse(UUID id, String name, String legalName, String taxIdentifier, String status) {

	public static CompanyResponse from(CompanyResult result) {
		return new CompanyResponse(result.id(), result.name(), result.legalName(), result.taxIdentifier(),
				result.status());
	}

	public static CompanyResponse from(AdminCompanyResult result) {
		return new CompanyResponse(result.id(), result.name(), result.legalName(), result.taxIdentifier(),
				result.status());
	}
}

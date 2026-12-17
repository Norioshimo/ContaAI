package xyz.orioportfolio.contaai.modules.companies.application.result;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;

/** Vista de una empresa para otros módulos (p. ej. auth), sin exponer el dominio. */
public record CompanyResult(UUID id, String name, String legalName, String taxIdentifier, String status,
		boolean active) {

	public static CompanyResult from(Company company) {
		return new CompanyResult(company.id(), company.name(), company.legalName(), company.taxIdentifier(),
				company.status().name(), company.isActive());
	}
}

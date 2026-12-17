package xyz.orioportfolio.contaai.modules.companies.application.result;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.companies.domain.model.Company;

/** Empresa vista por el SUPER_ADMIN, con su cantidad de usuarios. */
public record AdminCompanyResult(UUID id, String name, String legalName, String taxIdentifier, String status,
		long userCount, Instant createdAt) {

	public static AdminCompanyResult from(Company company, long userCount) {
		return new AdminCompanyResult(company.id(), company.name(), company.legalName(), company.taxIdentifier(),
				company.status().name(), userCount, company.createdAt());
	}
}

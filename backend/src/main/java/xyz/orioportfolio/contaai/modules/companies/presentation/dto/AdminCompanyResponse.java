package xyz.orioportfolio.contaai.modules.companies.presentation.dto;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;

public record AdminCompanyResponse(UUID id, String name, String legalName, String taxIdentifier, String status,
		long userCount, Instant createdAt) {

	public static AdminCompanyResponse from(AdminCompanyResult result) {
		return new AdminCompanyResponse(result.id(), result.name(), result.legalName(), result.taxIdentifier(),
				result.status(), result.userCount(), result.createdAt());
	}
}

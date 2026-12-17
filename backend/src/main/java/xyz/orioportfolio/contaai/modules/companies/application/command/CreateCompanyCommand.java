package xyz.orioportfolio.contaai.modules.companies.application.command;

/** Alta de una empresa junto con su primer ADMIN. */
public record CreateCompanyCommand(String name, String legalName, String taxIdentifier, String adminName,
		String adminEmail, String adminInitialPassword) {
}

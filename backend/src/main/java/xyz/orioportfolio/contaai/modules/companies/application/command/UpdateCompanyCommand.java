package xyz.orioportfolio.contaai.modules.companies.application.command;

import java.util.UUID;

/**
 * Edición parcial: un campo en null no se cambia; {@code legalName} o {@code taxIdentifier} en blanco
 * se borran.
 */
public record UpdateCompanyCommand(UUID companyId, String name, String legalName, String taxIdentifier) {
}

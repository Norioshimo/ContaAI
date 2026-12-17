package xyz.orioportfolio.contaai.modules.companies.application.command;

import java.util.UUID;

/** ADMIN adicional de una empresa, creado por el SUPER_ADMIN. */
public record CreateCompanyAdminCommand(UUID companyId, String name, String email, String initialPassword) {
}

package xyz.orioportfolio.contaai.modules.users.application.command;

import java.util.UUID;

/** @param role ADMIN, MANAGER o USER (texto, para que companies no dependa del dominio de users) */
public record CreateUserCommand(UUID companyId, String name, String email, String role, String initialPassword) {
}

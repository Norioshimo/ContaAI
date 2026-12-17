package xyz.orioportfolio.contaai.modules.users.application.command;

import java.util.UUID;

/**
 * Edición parcial: {@code name} o {@code role} en null no se cambian.
 *
 * @param actorId usuario que hace el cambio (no puede cambiar su propio rol)
 */
public record UpdateUserCommand(UUID companyId, UUID userId, UUID actorId, String name, String role) {
}

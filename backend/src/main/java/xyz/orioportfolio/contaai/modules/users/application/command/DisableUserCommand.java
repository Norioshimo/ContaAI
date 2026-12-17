package xyz.orioportfolio.contaai.modules.users.application.command;

import java.util.UUID;

/** @param actorId usuario que hace el cambio (no puede deshabilitarse a sí mismo) */
public record DisableUserCommand(UUID companyId, UUID userId, UUID actorId) {
}

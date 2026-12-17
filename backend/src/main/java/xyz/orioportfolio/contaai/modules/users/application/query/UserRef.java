package xyz.orioportfolio.contaai.modules.users.application.query;

import java.util.UUID;

/** Un usuario dentro de su empresa: toda búsqueda por id lleva el {@code companyId} del JWT. */
public record UserRef(UUID companyId, UUID userId) {
}

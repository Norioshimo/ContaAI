package xyz.orioportfolio.contaai.shared.security;

import java.util.UUID;

/** Usuario autenticado según su access token. {@code companyId} es null para el SUPER_ADMIN. */
public record CurrentUser(UUID userId, String role, UUID companyId) {
}

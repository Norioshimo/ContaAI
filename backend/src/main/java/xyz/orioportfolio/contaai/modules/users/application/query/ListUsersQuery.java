package xyz.orioportfolio.contaai.modules.users.application.query;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.util.PageQuery;

/**
 * Filtros opcionales (null = sin filtro).
 *
 * @param role   ADMIN, MANAGER o USER
 * @param status ACTIVE o DISABLED
 */
public record ListUsersQuery(UUID companyId, String q, String role, String status, PageQuery page) {
}

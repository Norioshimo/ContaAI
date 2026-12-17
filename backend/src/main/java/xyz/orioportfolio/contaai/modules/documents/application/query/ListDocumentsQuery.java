package xyz.orioportfolio.contaai.modules.documents.application.query;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.util.PageQuery;

/**
 * Filtros opcionales (null = sin filtro).
 *
 * @param status PENDING, PROCESSING, COMPLETED o FAILED
 * @param q      texto a buscar dentro del nombre, sin distinguir mayúsculas
 */
public record ListDocumentsQuery(UUID companyId, String status, String q, PageQuery page) {
}

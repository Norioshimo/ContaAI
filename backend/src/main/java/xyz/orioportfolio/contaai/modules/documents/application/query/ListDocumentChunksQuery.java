package xyz.orioportfolio.contaai.modules.documents.application.query;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.util.PageQuery;

public record ListDocumentChunksQuery(UUID companyId, UUID documentId, PageQuery page) {
}

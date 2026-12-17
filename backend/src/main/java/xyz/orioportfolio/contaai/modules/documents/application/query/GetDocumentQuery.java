package xyz.orioportfolio.contaai.modules.documents.application.query;

import java.util.UUID;

public record GetDocumentQuery(UUID companyId, UUID documentId) {
}

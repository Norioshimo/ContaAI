package xyz.orioportfolio.contaai.modules.documents.application.command;

import java.util.UUID;

public record DeleteDocumentCommand(UUID companyId, UUID documentId) {
}

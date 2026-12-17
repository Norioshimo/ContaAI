package xyz.orioportfolio.contaai.modules.documents.application.command;

import java.util.UUID;

public record ReprocessDocumentCommand(UUID companyId, UUID documentId) {
}

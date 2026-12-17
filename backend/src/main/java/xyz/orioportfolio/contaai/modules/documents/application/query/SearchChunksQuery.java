package xyz.orioportfolio.contaai.modules.documents.application.query;

import java.util.UUID;

public record SearchChunksQuery(UUID companyId, String text, int topK, double minScore) {
}

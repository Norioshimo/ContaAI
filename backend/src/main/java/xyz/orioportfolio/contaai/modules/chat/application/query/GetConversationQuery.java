package xyz.orioportfolio.contaai.modules.chat.application.query;

import java.util.UUID;

public record GetConversationQuery(UUID companyId, UUID userId, UUID conversationId) {
}

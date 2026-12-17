package xyz.orioportfolio.contaai.modules.chat.application.command;

import java.util.UUID;

public record DeleteConversationCommand(UUID companyId, UUID userId, UUID conversationId) {
}

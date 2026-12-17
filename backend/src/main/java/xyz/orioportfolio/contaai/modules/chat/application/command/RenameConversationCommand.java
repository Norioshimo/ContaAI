package xyz.orioportfolio.contaai.modules.chat.application.command;

import java.util.UUID;

public record RenameConversationCommand(UUID companyId, UUID userId, UUID conversationId, String title) {
}

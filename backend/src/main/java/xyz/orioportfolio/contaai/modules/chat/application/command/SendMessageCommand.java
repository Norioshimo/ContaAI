package xyz.orioportfolio.contaai.modules.chat.application.command;

import java.util.UUID;

public record SendMessageCommand(UUID companyId, UUID userId, UUID conversationId, String question) {
}

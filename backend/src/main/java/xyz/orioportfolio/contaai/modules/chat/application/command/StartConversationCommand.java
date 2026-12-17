package xyz.orioportfolio.contaai.modules.chat.application.command;

import java.util.UUID;

public record StartConversationCommand(UUID companyId, UUID userId) {
}

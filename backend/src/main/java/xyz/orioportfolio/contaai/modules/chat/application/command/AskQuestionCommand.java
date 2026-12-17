package xyz.orioportfolio.contaai.modules.chat.application.command;

import java.util.UUID;

public record AskQuestionCommand(UUID companyId, String question) {
}

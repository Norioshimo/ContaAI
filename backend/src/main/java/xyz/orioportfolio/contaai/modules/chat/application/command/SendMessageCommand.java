package xyz.orioportfolio.contaai.modules.chat.application.command;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;

public record SendMessageCommand(UUID companyId, UUID userId, UUID conversationId, String question,
		AnswerModel model) {

	/** Con el modelo predeterminado. */
	public SendMessageCommand(UUID companyId, UUID userId, UUID conversationId, String question) {
		this(companyId, userId, conversationId, question, null);
	}
}

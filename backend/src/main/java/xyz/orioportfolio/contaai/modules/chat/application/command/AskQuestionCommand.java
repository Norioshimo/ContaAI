package xyz.orioportfolio.contaai.modules.chat.application.command;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;

public record AskQuestionCommand(UUID companyId, String question,
		AnswerModel model) {

	/** Con el modelo predeterminado. */
	public AskQuestionCommand(UUID companyId, String question) {
		this(companyId, question, null);
	}
}

package xyz.orioportfolio.contaai.modules.chat.application.result;

import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;

public record ConversationDetailResult(UUID id, String title, List<MessageResult> messages) {

	public static ConversationDetailResult from(Conversation conversation) {
		return new ConversationDetailResult(conversation.id(), conversation.title(),
				conversation.messages().stream().map(MessageResult::from).toList());
	}
}

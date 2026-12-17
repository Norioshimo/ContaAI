package xyz.orioportfolio.contaai.modules.chat.application.result;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;

public record ConversationResult(UUID id, String title, Instant createdAt, Instant updatedAt) {

	public static ConversationResult from(Conversation conversation) {
		return new ConversationResult(conversation.id(), conversation.title(), conversation.createdAt(),
				conversation.updatedAt());
	}
}

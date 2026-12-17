package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;

public record ConversationResponse(UUID id, String title, Instant createdAt, Instant updatedAt) {

	public static ConversationResponse from(ConversationResult result) {
		return new ConversationResponse(result.id(), result.title(), result.createdAt(), result.updatedAt());
	}
}

package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import java.time.Instant;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;

public record ConversationSummaryResponse(UUID id, String title, Instant updatedAt) {

	public static ConversationSummaryResponse from(ConversationResult result) {
		return new ConversationSummaryResponse(result.id(), result.title(), result.updatedAt());
	}
}

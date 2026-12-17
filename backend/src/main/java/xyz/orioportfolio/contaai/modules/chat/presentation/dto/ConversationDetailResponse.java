package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationDetailResult;

public record ConversationDetailResponse(UUID id, String title, List<MessageResponse> messages) {

	public static ConversationDetailResponse from(ConversationDetailResult result) {
		return new ConversationDetailResponse(result.id(), result.title(),
				result.messages().stream().map(MessageResponse::from).toList());
	}
}

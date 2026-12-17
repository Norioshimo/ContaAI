package xyz.orioportfolio.contaai.modules.chat.application.result;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Message;

public record MessageResult(UUID id, String role, String content, Boolean grounded, Instant createdAt,
		List<MessageSourceResult> sources) {

	public static MessageResult from(Message message) {
		return new MessageResult(message.id(), message.role().name(), message.content(), message.grounded(),
				message.createdAt(), message.sources().stream().map(MessageSourceResult::from).toList());
	}
}

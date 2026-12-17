package xyz.orioportfolio.contaai.modules.chat.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Mensaje de una conversación; no cambia una vez creado. {@code grounded} es null en los mensajes USER. */
public record Message(UUID id, MessageRole role, String content, Boolean grounded, Instant createdAt,
		List<MessageSource> sources) {

	public Message {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(role, "role");
		Objects.requireNonNull(content, "content");
		Objects.requireNonNull(createdAt, "createdAt");
		sources = List.copyOf(sources);
	}

	static Message question(String content, Instant now) {
		return new Message(UUID.randomUUID(), MessageRole.USER, content, null, now, List.of());
	}

	static Message answer(String content, boolean grounded, List<MessageSource> sources, Instant now) {
		return new Message(UUID.randomUUID(), MessageRole.ASSISTANT, content, grounded, now, sources);
	}
}

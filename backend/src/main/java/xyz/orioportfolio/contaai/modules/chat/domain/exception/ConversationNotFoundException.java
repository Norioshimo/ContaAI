package xyz.orioportfolio.contaai.modules.chat.domain.exception;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.exception.NotFoundException;

public class ConversationNotFoundException extends NotFoundException {

	public ConversationNotFoundException(UUID id) {
		super("CONVERSATION_NOT_FOUND", "No existe la conversación " + id + ".");
	}
}

package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.chat.application.command.DeleteConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.ConversationNotFoundException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

@Service
public class DeleteConversationUseCase {

	private final ConversationRepository conversations;

	public DeleteConversationUseCase(ConversationRepository conversations) {
		this.conversations = conversations;
	}

	@Transactional
	public void execute(DeleteConversationCommand command) {
		Conversation conversation = conversations
				.findByIdAndOwner(command.conversationId(), command.userId(), command.companyId())
				.orElseThrow(() -> new ConversationNotFoundException(command.conversationId()));
		conversations.delete(conversation);
	}
}

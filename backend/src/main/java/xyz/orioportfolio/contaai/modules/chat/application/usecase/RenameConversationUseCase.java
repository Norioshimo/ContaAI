package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.chat.application.command.RenameConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.ConversationNotFoundException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

@Service
public class RenameConversationUseCase {

	private final ConversationRepository conversations;

	public RenameConversationUseCase(ConversationRepository conversations) {
		this.conversations = conversations;
	}

	@Transactional
	public ConversationResult execute(RenameConversationCommand command) {
		Conversation conversation = conversations
				.findByIdAndOwner(command.conversationId(), command.userId(), command.companyId())
				.orElseThrow(() -> new ConversationNotFoundException(command.conversationId()));
		conversation.rename(command.title());
		conversations.save(conversation);
		return ConversationResult.from(conversation);
	}
}

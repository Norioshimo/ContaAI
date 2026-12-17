package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.chat.application.query.GetConversationQuery;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationDetailResult;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.ConversationNotFoundException;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

@Service
public class GetConversationUseCase {

	private final ConversationRepository conversations;

	public GetConversationUseCase(ConversationRepository conversations) {
		this.conversations = conversations;
	}

	public ConversationDetailResult execute(GetConversationQuery query) {
		return conversations.findByIdAndOwner(query.conversationId(), query.userId(), query.companyId())
				.map(ConversationDetailResult::from)
				.orElseThrow(() -> new ConversationNotFoundException(query.conversationId()));
	}
}

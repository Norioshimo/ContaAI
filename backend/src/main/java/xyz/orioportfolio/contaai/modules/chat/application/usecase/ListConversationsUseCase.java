package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.chat.application.query.ListConversationsQuery;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@Service
public class ListConversationsUseCase {

	private final ConversationRepository conversations;

	public ListConversationsUseCase(ConversationRepository conversations) {
		this.conversations = conversations;
	}

	public PageResult<ConversationResult> execute(ListConversationsQuery query) {
		return conversations.findAllByOwner(query.userId(), query.companyId(), query.page())
				.map(ConversationResult::from);
	}
}

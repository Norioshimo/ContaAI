package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationStats;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

/** Cantidad de conversaciones de la empresa y del usuario. */
@Service
public class GetConversationStatsUseCase {

	private final ConversationRepository conversations;

	public GetConversationStatsUseCase(ConversationRepository conversations) {
		this.conversations = conversations;
	}

	@Transactional(readOnly = true)
	public ConversationStats execute(UUID companyId, UUID userId) {
		return new ConversationStats(conversations.countByCompany(companyId),
				conversations.countByOwner(userId, companyId));
	}
}

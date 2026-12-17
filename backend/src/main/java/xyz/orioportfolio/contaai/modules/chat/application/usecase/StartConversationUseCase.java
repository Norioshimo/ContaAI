package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import java.time.Clock;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.chat.application.command.StartConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

@Service
public class StartConversationUseCase {

	private final ConversationRepository conversations;
	private final Clock clock;

	public StartConversationUseCase(ConversationRepository conversations, Clock clock) {
		this.conversations = conversations;
		this.clock = clock;
	}

	@Transactional
	public ConversationResult execute(StartConversationCommand command) {
		Conversation conversation = Conversation.start(command.companyId(), command.userId(),
				clock.instant().truncatedTo(ChronoUnit.MICROS));
		conversations.save(conversation);
		return ConversationResult.from(conversation);
	}
}

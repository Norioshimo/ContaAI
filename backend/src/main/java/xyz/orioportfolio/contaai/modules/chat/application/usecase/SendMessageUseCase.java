package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.chat.application.command.AskQuestionCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.SendMessageCommand;
import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.MessageResult;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.ConversationNotFoundException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Message;
import xyz.orioportfolio.contaai.modules.chat.domain.model.MessageSource;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

/**
 * Pregunta dentro de una conversación. Si el asistente falla no se guarda nada.
 * <p>
 * No es transaccional, para no retener una conexión mientras responde el modelo.
 */
@Service
public class SendMessageUseCase {

	private final ConversationRepository conversations;
	private final AskQuestionUseCase askQuestion;
	private final Clock clock;

	public SendMessageUseCase(ConversationRepository conversations, AskQuestionUseCase askQuestion, Clock clock) {
		this.conversations = conversations;
		this.askQuestion = askQuestion;
		this.clock = clock;
	}

	public MessageResult execute(SendMessageCommand command) {
		// Antes de llamar al modelo: una conversación ajena no debe consumir ninguna llamada.
		load(command);
		Instant askedAt = now();
		AnswerResult answer = askQuestion.execute(new AskQuestionCommand(command.companyId(), command.question(),
				command.model()));
		// Se vuelve a cargar: mientras respondía el modelo pudieron renombrarla o eliminarla.
		Conversation conversation = load(command);
		List<MessageSource> sources = answer.sources().stream()
				.map(source -> MessageSource.create(source.ref(), source.documentId(), source.chunkId(),
						source.filename(), source.pageNumber(), source.score(), source.excerpt()))
				.toList();
		Message reply = conversation.addExchange(command.question(), answer.answer(), answer.grounded(), sources,
				askedAt, now());
		conversations.save(conversation);
		return MessageResult.from(reply);
	}

	private Instant now() {
		return clock.instant().truncatedTo(ChronoUnit.MICROS);
	}

	private Conversation load(SendMessageCommand command) {
		return conversations.findByIdAndOwner(command.conversationId(), command.userId(), command.companyId())
				.orElseThrow(() -> new ConversationNotFoundException(command.conversationId()));
	}
}

package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.chat.application.command.AskQuestionCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.SendMessageCommand;
import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.MessageResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.SourceResult;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.AssistantUnavailableException;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.ConversationNotFoundException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;

class SendMessageUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
	private static final UUID COMPANY = UUID.randomUUID();
	private static final UUID USER = UUID.randomUUID();

	private final ConversationRepository repository = mock(ConversationRepository.class);
	private final AskQuestionUseCase askQuestion = mock(AskQuestionUseCase.class);
	private final SendMessageUseCase useCase = new SendMessageUseCase(repository, askQuestion,
			Clock.fixed(NOW, ZoneOffset.UTC));

	@Test
	void guardaElIntercambioYDevuelveLaRespuestaConSusFuentes() {
		Conversation conversation = existing();
		SourceResult source = new SourceResult(1, UUID.randomUUID(), UUID.randomUUID(), "iva.pdf", 2, 0.9, "texto");
		when(askQuestion.execute(new AskQuestionCommand(COMPANY, "¿IVA?")))
				.thenReturn(new AnswerResult("El 12 [1].", true, List.of(source)));

		MessageResult result = useCase.execute(command(conversation.id()));

		assertThat(result.role()).isEqualTo("ASSISTANT");
		assertThat(result.content()).isEqualTo("El 12 [1].");
		assertThat(result.sources()).singleElement().satisfies(saved -> {
			assertThat(saved.ref()).isEqualTo(1);
			assertThat(saved.documentId()).isEqualTo(source.documentId());
			assertThat(saved.relevanceScore()).isEqualTo(0.9);
		});
		assertThat(conversation.messages()).hasSize(2);
		verify(repository).save(conversation);
	}

	@Test
	void siElAsistenteFalla_noGuardaNada() {
		Conversation conversation = existing();
		when(askQuestion.execute(any()))
				.thenThrow(new AssistantUnavailableException(new RuntimeException("timeout")));

		assertThatThrownBy(() -> useCase.execute(command(conversation.id())))
				.isInstanceOf(AssistantUnavailableException.class);
		verify(repository, never()).save(any());
	}

	@Test
	void conversacionAjena_noLlamaAlModelo() {
		assertThatThrownBy(() -> useCase.execute(command(UUID.randomUUID())))
				.isInstanceOf(ConversationNotFoundException.class);
		verifyNoInteractions(askQuestion);
	}

	@Test
	void siSeEliminaMientrasRespondeElModelo_noLaVuelveACrear() {
		Conversation conversation = Conversation.start(COMPANY, USER, NOW);
		when(repository.findByIdAndOwner(conversation.id(), USER, COMPANY))
				.thenReturn(Optional.of(conversation), Optional.empty());
		when(askQuestion.execute(any())).thenReturn(new AnswerResult("R", false, List.of()));

		assertThatThrownBy(() -> useCase.execute(command(conversation.id())))
				.isInstanceOf(ConversationNotFoundException.class);
		verify(repository, never()).save(any());
	}

	private SendMessageCommand command(UUID conversationId) {
		return new SendMessageCommand(COMPANY, USER, conversationId, "¿IVA?");
	}

	private Conversation existing() {
		Conversation conversation = Conversation.start(COMPANY, USER, NOW);
		when(repository.findByIdAndOwner(conversation.id(), USER, COMPANY)).thenReturn(Optional.of(conversation));
		return conversation;
	}
}

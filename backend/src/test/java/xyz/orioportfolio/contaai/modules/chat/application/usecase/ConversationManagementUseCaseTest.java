package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.chat.application.command.DeleteConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.RenameConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.StartConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.query.GetConversationQuery;
import xyz.orioportfolio.contaai.modules.chat.application.query.ListConversationsQuery;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.ConversationNotFoundException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.Conversation;
import xyz.orioportfolio.contaai.modules.chat.domain.port.ConversationRepository;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

class ConversationManagementUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
	private static final UUID COMPANY = UUID.randomUUID();
	private static final UUID USER = UUID.randomUUID();

	private final ConversationRepository repository = mock(ConversationRepository.class);

	@Test
	void crear_guardaUnaConversacionDelUsuario() {
		var result = new StartConversationUseCase(repository, Clock.fixed(NOW, ZoneOffset.UTC))
				.execute(new StartConversationCommand(COMPANY, USER));

		assertThat(result.title()).isNull();
		assertThat(result.createdAt()).isEqualTo(NOW);
		verify(repository).save(any(Conversation.class));
	}

	@Test
	void listarYObtener_devuelvenLasDelDueno() {
		Conversation conversation = existing();
		PageQuery page = PageQuery.of(0, 10);
		when(repository.findAllByOwner(USER, COMPANY, page))
				.thenReturn(PageResult.of(List.of(conversation), page, 1));

		assertThat(new ListConversationsUseCase(repository)
				.execute(new ListConversationsQuery(COMPANY, USER, page)).content())
				.singleElement().satisfies(item -> assertThat(item.id()).isEqualTo(conversation.id()));
		assertThat(new GetConversationUseCase(repository)
				.execute(new GetConversationQuery(COMPANY, USER, conversation.id())).id())
				.isEqualTo(conversation.id());
	}

	@Test
	void renombrar_guardaElTituloNuevo() {
		Conversation conversation = existing();

		var result = new RenameConversationUseCase(repository)
				.execute(new RenameConversationCommand(COMPANY, USER, conversation.id(), "Nuevo"));

		assertThat(result.title()).isEqualTo("Nuevo");
		verify(repository).save(conversation);
	}

	@Test
	void eliminar_borraLaConversacion() {
		Conversation conversation = existing();

		new DeleteConversationUseCase(repository)
				.execute(new DeleteConversationCommand(COMPANY, USER, conversation.id()));

		verify(repository).delete(conversation);
	}

	@Test
	void conversacionAjenaOInexistente_lanzaNotFoundYNoModifica() {
		UUID id = UUID.randomUUID();

		assertThatThrownBy(() -> new GetConversationUseCase(repository)
				.execute(new GetConversationQuery(COMPANY, USER, id)))
				.isInstanceOf(ConversationNotFoundException.class);
		assertThatThrownBy(() -> new RenameConversationUseCase(repository)
				.execute(new RenameConversationCommand(COMPANY, USER, id, "x")))
				.isInstanceOf(ConversationNotFoundException.class);
		assertThatThrownBy(() -> new DeleteConversationUseCase(repository)
				.execute(new DeleteConversationCommand(COMPANY, USER, id)))
				.isInstanceOf(ConversationNotFoundException.class);
		verify(repository, never()).save(any());
		verify(repository, never()).delete(any());
	}

	private Conversation existing() {
		Conversation conversation = Conversation.start(COMPANY, USER, NOW);
		when(repository.findByIdAndOwner(conversation.id(), USER, COMPANY)).thenReturn(Optional.of(conversation));
		return conversation;
	}
}

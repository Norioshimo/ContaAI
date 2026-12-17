package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.chat.application.command.AskQuestionCommand;
import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.AssistantUnavailableException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.GroundedAnswer;
import xyz.orioportfolio.contaai.modules.chat.domain.port.AnswerGenerator;
import xyz.orioportfolio.contaai.modules.chat.domain.port.RetrievalPolicy;
import xyz.orioportfolio.contaai.modules.documents.application.query.SearchChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.ChunkMatch;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.SearchDocumentChunksUseCase;
import xyz.orioportfolio.contaai.shared.exception.ServiceUnavailableException;

class AskQuestionUseCaseTest {

	private final SearchDocumentChunksUseCase search = mock(SearchDocumentChunksUseCase.class);
	private final AnswerGenerator generator = mock(AnswerGenerator.class);
	private final RetrievalPolicy policy = mock(RetrievalPolicy.class);
	private final AskQuestionUseCase useCase = new AskQuestionUseCase(search, generator, policy);

	private final UUID companyId = UUID.randomUUID();
	private final AskQuestionCommand command = new AskQuestionCommand(companyId, "¿Cuándo vence?");
	private final SearchChunksQuery query = new SearchChunksQuery(companyId, "¿Cuándo vence?", 4, 0.7);

	@BeforeEach
	void setUp() {
		when(policy.topK()).thenReturn(4);
		when(policy.minScore()).thenReturn(0.7);
	}

	@Test
	void sinFragmentosNoSeInvocaAlModelo() {
		when(search.execute(query)).thenReturn(List.of());

		AnswerResult result = useCase.execute(command);

		assertThat(result.answer()).isEqualTo(GroundedAnswer.NO_CONTEXT_TEXT);
		assertThat(result.grounded()).isFalse();
		assertThat(result.sources()).isEmpty();
		verifyNoInteractions(generator);
	}

	@Test
	void respondeConLasFuentesCitadas() {
		ChunkMatch match = new ChunkMatch(UUID.randomUUID(), UUID.randomUUID(), "iva.pdf", 2, "Vence el 12.", 0.9);
		when(search.execute(query)).thenReturn(List.of(match));
		when(generator.generate(eq("¿Cuándo vence?"), any(), any())).thenReturn("El 12 [1].");

		AnswerResult result = useCase.execute(command);

		verify(search).execute(query);
		assertThat(result.grounded()).isTrue();
		assertThat(result.sources()).singleElement().satisfies(source -> {
			assertThat(source.ref()).isEqualTo(1);
			assertThat(source.chunkId()).isEqualTo(match.chunkId());
			assertThat(source.filename()).isEqualTo("iva.pdf");
			assertThat(source.pageNumber()).isEqualTo(2);
			assertThat(source.excerpt()).isEqualTo("Vence el 12.");
		});
	}

	@Test
	void siLaBusquedaNoEstaDisponible_elAsistenteTampoco() {
		when(search.execute(query)).thenThrow(new ServiceUnavailableException("EMBEDDING_UNAVAILABLE", "x", null));

		assertThatThrownBy(() -> useCase.execute(command)).isInstanceOf(AssistantUnavailableException.class);
		verifyNoInteractions(generator);
	}
}

package xyz.orioportfolio.contaai.modules.chat.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import xyz.orioportfolio.contaai.modules.chat.domain.exception.AssistantUnavailableException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;
import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModelOption;
import xyz.orioportfolio.contaai.modules.chat.domain.model.ContextFragment;

class GeminiAnswerAdapterTest {

	private final ChatModel chatModel = mock(ChatModel.class);
	private final ChatModelProperties properties = new ChatModelProperties("", "gemini-3.5-flash-lite", "gemini-3.8-flash", AnswerModel.FAST, 0.2);
	private final GeminiAnswerAdapter adapter = new GeminiAnswerAdapter(properties, chatModel);

	private final List<ContextFragment> context = List.of(
			new ContextFragment(UUID.randomUUID(), UUID.randomUUID(), "iva.pdf", 2, "Vence el {día} 12.", 0.9),
			new ContextFragment(UUID.randomUUID(), UUID.randomUUID(), "notas.txt", null, "Otro dato.", 0.8));

	@Test
	void armaElPromptConElContextoNumerado() {
		when(chatModel.call(any(Prompt.class)))
				.thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("El 12 [1].")))));

		assertThat(adapter.generate("¿Cuándo {vence}?", context, null)).isEqualTo("El 12 [1].");

		ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
		verify(chatModel).call(prompt.capture());
		assertThat(prompt.getValue().getSystemMessage().getText()).contains("SIN_CONTEXTO", "español");
		// StringTemplate usa el salto de línea del sistema.
		assertThat(prompt.getValue().getUserMessage().getText().replace("\r\n", "\n")).contains("[1] iva.pdf, página 2",
				"Vence el {día} 12.", "[2] notas.txt\n", "Pregunta: ¿Cuándo {vence}?");
	}

	@Test
	void usaElModeloElegidoOElPredeterminado() {
		when(chatModel.call(any(Prompt.class)))
				.thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("ok")))));

		adapter.generate("x", context, null);
		adapter.generate("x", context, AnswerModel.ADVANCED);

		ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
		verify(chatModel, times(2)).call(prompt.capture());
		assertThat(prompt.getAllValues()).extracting(sent -> sent.getOptions().getModel())
				.containsExactly("gemini-3.5-flash-lite", "gemini-3.8-flash");
		assertThat(adapter.options()).containsExactly(
				new AnswerModelOption(AnswerModel.FAST, "gemini-3.5-flash-lite", true),
				new AnswerModelOption(AnswerModel.ADVANCED, "gemini-3.8-flash", false));
	}

	@Test
	void unErrorDelModeloSeTraduceANoDisponible() {
		when(chatModel.call(any(Prompt.class))).thenThrow(new IllegalStateException("429 quota"));

		assertThatThrownBy(() -> adapter.generate("x", context, null)).isInstanceOf(AssistantUnavailableException.class);
	}

	@Test
	void unaRespuestaVaciaSeTraduceANoDisponible() {
		when(chatModel.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of()));

		assertThatThrownBy(() -> adapter.generate("x", context, null)).isInstanceOf(AssistantUnavailableException.class);
	}

	@Test
	void sinApiKeyResponde503() {
		assertThatThrownBy(() -> new GeminiAnswerAdapter(properties).generate("x", context, null))
				.isInstanceOf(AssistantUnavailableException.class);
	}
}

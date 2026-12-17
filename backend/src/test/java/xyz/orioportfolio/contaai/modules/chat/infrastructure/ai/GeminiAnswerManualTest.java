package xyz.orioportfolio.contaai.modules.chat.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;
import xyz.orioportfolio.contaai.modules.chat.domain.model.ContextFragment;

/**
 * Prueba manual contra Gemini: solo corre si GEMINI_API_KEY está en el entorno.
 * {@code $env:GEMINI_API_KEY="..."; .\mvnw.cmd test -Dtest=GeminiAnswerManualTest}
 */
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
class GeminiAnswerManualTest {

	@Test
	void unaPreguntaSimpleObtieneRespuesta() {
		String model = System.getenv().getOrDefault("GEMINI_CHAT_MODEL", "gemini-3.8-flash");
		GeminiAnswerAdapter adapter = new GeminiAnswerAdapter(
				new ChatModelProperties(System.getenv("GEMINI_API_KEY"), model, model, AnswerModel.ADVANCED, 0.2));

		String answer = adapter.generate("¿Qué día vence la declaración?", List.of(new ContextFragment(
				UUID.randomUUID(), UUID.randomUUID(), "demo.txt", null,
				"La declaración mensual vence el día 12 del mes siguiente.", 0.9)), null);

		assertThat(answer).contains("12");
	}
}

package xyz.orioportfolio.contaai.modules.chat.infrastructure.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;

/**
 * Modelos de chat de Gemini. {@code apiKey} es la misma GEMINI_API_KEY de los embeddings y puede faltar al arrancar:
 * sin ella cada pregunta que llegue al modelo responde 503.
 */
@ConfigurationProperties("app.chat")
public record ChatModelProperties(String apiKey, String fastModel, String advancedModel, AnswerModel defaultModel,
		double temperature) {

	public ChatModelProperties {
		if (fastModel == null || fastModel.isBlank()) {
			throw new IllegalArgumentException("Falta GEMINI_CHAT_FAST_MODEL: el modelo rápido.");
		}
		if (advancedModel == null || advancedModel.isBlank()) {
			throw new IllegalArgumentException("Falta GEMINI_CHAT_MODEL: el modelo avanzado.");
		}
		if (defaultModel == null) {
			throw new IllegalArgumentException("Falta GEMINI_CHAT_DEFAULT: FAST o ADVANCED.");
		}
		if (temperature < 0 || temperature > 2) {
			throw new IllegalArgumentException("GEMINI_CHAT_TEMPERATURE debe estar entre 0 y 2.");
		}
	}

	public String modelName(AnswerModel model) {
		return model == AnswerModel.FAST ? fastModel : advancedModel;
	}

	public boolean hasApiKey() {
		return apiKey != null && !apiKey.isBlank();
	}

	/** Sin la API key, para que nunca termine en un log. */
	@Override
	public String toString() {
		return "ChatModelProperties[fastModel=" + fastModel + ", advancedModel=" + advancedModel
				+ ", defaultModel=" + defaultModel + ", temperature=" + temperature + "]";
	}
}

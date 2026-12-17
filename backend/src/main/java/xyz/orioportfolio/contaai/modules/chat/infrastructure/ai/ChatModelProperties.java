package xyz.orioportfolio.contaai.modules.chat.infrastructure.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Modelo de chat de Gemini. {@code apiKey} es la misma GEMINI_API_KEY de los embeddings y puede faltar al arrancar:
 * sin ella cada pregunta que llegue al modelo responde 503.
 */
@ConfigurationProperties("app.chat")
public record ChatModelProperties(String apiKey, String model, double temperature) {

	public ChatModelProperties {
		if (model == null || model.isBlank()) {
			throw new IllegalArgumentException("Falta GEMINI_CHAT_MODEL: el modelo de chat.");
		}
		if (temperature < 0 || temperature > 2) {
			throw new IllegalArgumentException("GEMINI_CHAT_TEMPERATURE debe estar entre 0 y 2.");
		}
	}

	public boolean hasApiKey() {
		return apiKey != null && !apiKey.isBlank();
	}

	/** Sin la API key, para que nunca termine en un log. */
	@Override
	public String toString() {
		return "ChatModelProperties[model=" + model + ", temperature=" + temperature + "]";
	}
}

package xyz.orioportfolio.contaai.modules.documents.infrastructure.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Modelo de embeddings de Gemini. {@code apiKey} sale de GEMINI_API_KEY y puede faltar al arrancar: sin ella
 * la aplicación levanta igual y cada documento falla al procesarse con un mensaje que lo indica.
 *
 * @param dimensions dimensión de los vectores; tiene que coincidir con la columna {@code vector(768)}
 * @param batchSize  textos por llamada a la API
 */
@ConfigurationProperties("app.embedding")
public record EmbeddingProperties(String apiKey, String model, int dimensions, int batchSize) {

	public EmbeddingProperties {
		if (model == null || model.isBlank()) {
			throw new IllegalArgumentException("Falta GEMINI_EMBEDDING_MODEL: el modelo de embeddings.");
		}
		if (dimensions < 1) {
			throw new IllegalArgumentException("EMBEDDING_DIMENSIONS debe ser mayor que 0.");
		}
		if (batchSize < 1) {
			throw new IllegalArgumentException("EMBEDDING_BATCH_SIZE debe ser mayor que 0.");
		}
	}

	public boolean hasApiKey() {
		return apiKey != null && !apiKey.isBlank();
	}

	/** Sin la API key, para que nunca termine en un log. */
	@Override
	public String toString() {
		return "EmbeddingProperties[model=" + model + ", dimensions=" + dimensions + ", batchSize=" + batchSize + "]";
	}
}

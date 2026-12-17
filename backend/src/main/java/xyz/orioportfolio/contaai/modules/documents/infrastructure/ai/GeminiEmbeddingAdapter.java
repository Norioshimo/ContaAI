package xyz.orioportfolio.contaai.modules.documents.infrastructure.ai;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.google.genai.embedding.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions.TaskType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;

import com.google.genai.errors.ApiException;
import com.google.genai.errors.GenAiIOException;

import xyz.orioportfolio.contaai.modules.documents.domain.model.EmbeddingPurpose;
import xyz.orioportfolio.contaai.modules.documents.domain.port.EmbeddingGenerator;

/**
 * Embeddings con Gemini (API key) a través de Spring AI. Envía los textos en lotes de {@code batchSize}, con el
 * task type que corresponde al propósito, y comprueba que cada vector tenga la dimensión configurada.
 * <p>
 * Spring AI reintenta cada lote ante 429, 5xx o errores de red, con backoff exponencial; el resto de los errores
 * (p. ej. una API key inválida) falla enseguida y el documento se reintenta en el siguiente ciclo.
 * <p>
 * El modelo se crea en la primera llamada: sin GEMINI_API_KEY la aplicación arranca igual.
 */
@Component
@EnableConfigurationProperties(EmbeddingProperties.class)
public class GeminiEmbeddingAdapter implements EmbeddingGenerator {

	static final RetryPolicy RETRY_POLICY = RetryPolicy.builder()
			.maxRetries(4)
			.delay(Duration.ofSeconds(2))
			.multiplier(2)
			.maxDelay(Duration.ofSeconds(30))
			.predicate(GeminiEmbeddingAdapter::isTransient)
			.build();

	private final EmbeddingProperties properties;
	private volatile GoogleGenAiTextEmbeddingModel model;

	public GeminiEmbeddingAdapter(EmbeddingProperties properties) {
		this.properties = properties;
	}

	@Override
	public List<float[]> embed(List<String> texts, EmbeddingPurpose purpose) {
		if (texts.isEmpty()) {
			return List.of();
		}
		GoogleGenAiTextEmbeddingOptions options = GoogleGenAiTextEmbeddingOptions.builder()
				.model(properties.model())
				.dimensions(properties.dimensions())
				.taskType(taskType(purpose))
				.build();
		List<float[]> vectors = new ArrayList<>(texts.size());
		for (int from = 0; from < texts.size(); from += properties.batchSize()) {
			List<String> batch = texts.subList(from, Math.min(from + properties.batchSize(), texts.size()));
			vectors.addAll(embedBatch(batch, options));
		}
		return vectors;
	}

	private List<float[]> embedBatch(List<String> batch, GoogleGenAiTextEmbeddingOptions options) {
		EmbeddingResponse response = model().call(new EmbeddingRequest(batch, options));
		List<float[]> vectors = response.getResults().stream()
				.sorted(Comparator.comparingInt(Embedding::getIndex))
				.map(Embedding::getOutput)
				.toList();
		if (vectors.size() != batch.size()) {
			throw new IllegalStateException("Gemini devolvió " + vectors.size() + " embeddings para " + batch.size()
					+ " textos.");
		}
		for (float[] vector : vectors) {
			if (vector.length != properties.dimensions()) {
				throw new IllegalStateException("Gemini devolvió un embedding de " + vector.length
						+ " dimensiones; se esperaban " + properties.dimensions() + ".");
			}
		}
		return vectors;
	}

	static TaskType taskType(EmbeddingPurpose purpose) {
		return switch (purpose) {
			case DOCUMENT -> TaskType.RETRIEVAL_DOCUMENT;
			case QUERY -> TaskType.RETRIEVAL_QUERY;
		};
	}

	/** 429, 5xx y errores de red se reintentan; cualquier otro error, no. */
	static boolean isTransient(Throwable error) {
		for (Throwable current = error; current != null; current = current.getCause()) {
			if (current instanceof ApiException api) {
				return api.code() == 429 || api.code() >= 500;
			}
			if (current instanceof GenAiIOException) {
				return true;
			}
		}
		return false;
	}

	private GoogleGenAiTextEmbeddingModel model() {
		GoogleGenAiTextEmbeddingModel current = model;
		if (current == null) {
			synchronized (this) {
				current = model;
				if (current == null) {
					current = createModel();
					model = current;
				}
			}
		}
		return current;
	}

	private GoogleGenAiTextEmbeddingModel createModel() {
		if (!properties.hasApiKey()) {
			throw new IllegalStateException("Falta GEMINI_API_KEY: no se pueden generar embeddings.");
		}
		GoogleGenAiEmbeddingConnectionDetails connection = GoogleGenAiEmbeddingConnectionDetails.builder()
				.apiKey(properties.apiKey())
				.build();
		GoogleGenAiTextEmbeddingOptions defaults = GoogleGenAiTextEmbeddingOptions.builder()
				.model(properties.model())
				.dimensions(properties.dimensions())
				.taskType(TaskType.RETRIEVAL_DOCUMENT)
				.build();
		return new GoogleGenAiTextEmbeddingModel(connection, defaults, new RetryTemplate(RETRY_POLICY));
	}
}

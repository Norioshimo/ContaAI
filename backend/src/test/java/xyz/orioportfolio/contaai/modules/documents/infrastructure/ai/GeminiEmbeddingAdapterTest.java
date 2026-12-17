package xyz.orioportfolio.contaai.modules.documents.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions.TaskType;

import com.google.genai.errors.ApiException;
import com.google.genai.errors.GenAiIOException;

import xyz.orioportfolio.contaai.modules.documents.domain.model.EmbeddingPurpose;

class GeminiEmbeddingAdapterTest {

	@Test
	void taskTypeSegunElProposito() {
		assertThat(GeminiEmbeddingAdapter.taskType(EmbeddingPurpose.DOCUMENT)).isEqualTo(TaskType.RETRIEVAL_DOCUMENT);
		assertThat(GeminiEmbeddingAdapter.taskType(EmbeddingPurpose.QUERY)).isEqualTo(TaskType.RETRIEVAL_QUERY);
	}

	@Test
	void reintentaSolo429_5xxYErroresDeRed() {
		assertThat(GeminiEmbeddingAdapter.isTransient(new ApiException(429, "RESOURCE_EXHAUSTED", "cuota"))).isTrue();
		assertThat(GeminiEmbeddingAdapter.isTransient(new ApiException(503, "UNAVAILABLE", "caído"))).isTrue();
		assertThat(GeminiEmbeddingAdapter.isTransient(new RuntimeException(new ApiException(500, "INTERNAL", "x"))))
				.isTrue();
		assertThat(GeminiEmbeddingAdapter.isTransient(new GenAiIOException("timeout"))).isTrue();
		assertThat(GeminiEmbeddingAdapter.isTransient(new ApiException(400, "INVALID_ARGUMENT", "API key not valid")))
				.isFalse();
		assertThat(GeminiEmbeddingAdapter.isTransient(new IllegalStateException("otro"))).isFalse();
	}

	@Test
	void sinApiKey_fallaAlGenerarConMensajeClaro() {
		GeminiEmbeddingAdapter adapter = new GeminiEmbeddingAdapter(
				new EmbeddingProperties("", "gemini-embedding-001", 768, 50));

		assertThatThrownBy(() -> adapter.embed(List.of("hola"), EmbeddingPurpose.DOCUMENT))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("GEMINI_API_KEY");
	}

	@Test
	void listaVacia_noLlamaALaApi() {
		GeminiEmbeddingAdapter adapter = new GeminiEmbeddingAdapter(
				new EmbeddingProperties("", "gemini-embedding-001", 768, 50));

		assertThat(adapter.embed(List.of(), EmbeddingPurpose.DOCUMENT)).isEmpty();
	}

	@Test
	void toStringNoMuestraLaApiKey() {
		assertThat(new EmbeddingProperties("secreta-123", "gemini-embedding-001", 768, 50).toString())
				.doesNotContain("secreta-123");
	}

	/** Prueba manual contra Gemini: corre solo si GEMINI_API_KEY está definida en el entorno. */
	@Test
	@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
	void conApiKeyReal_devuelveVectoresDe768() {
		GeminiEmbeddingAdapter adapter = new GeminiEmbeddingAdapter(
				new EmbeddingProperties(System.getenv("GEMINI_API_KEY"), "gemini-embedding-001", 768, 2));

		List<float[]> vectors = adapter.embed(List.of("El IVA se declara mensualmente.", "Balance general",
				"Plan de cuentas"), EmbeddingPurpose.DOCUMENT);

		assertThat(vectors).hasSize(3).allSatisfy(vector -> assertThat(vector).hasSize(768));
	}
}

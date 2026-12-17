package xyz.orioportfolio.contaai.modules.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.modules.chat.domain.model.GroundedAnswer;
import xyz.orioportfolio.contaai.modules.chat.domain.port.AnswerGenerator;
import xyz.orioportfolio.contaai.ApiTestSupport;
import xyz.orioportfolio.contaai.ApiTestSupport.SeededUser;
import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ProcessNextDocumentUseCase;
import xyz.orioportfolio.contaai.modules.documents.domain.port.EmbeddingGenerator;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/**
 * Criterios de aceptación de SPEC 06 contra la aplicación completa y PostgreSQL con pgvector, con un generador de
 * embeddings y un modelo falsos. Los textos que hablan de "IVA" tienen similitud 1 entre sí, los "parciales" 0,6 y
 * el resto 0. RAG_TOP_K y RAG_MIN_SCORE se cambian por propiedades, sin recompilar.
 */
@SpringBootTest(properties = { "RAG_TOP_K=2", "RAG_MIN_SCORE=0.8" })
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({ TestcontainersConfig.class, QuestionIntegrationTest.Fakes.class })
class QuestionIntegrationTest {

	/** Respuesta del modelo falso y cuántas veces se lo llamó. */
	static volatile String modelAnswer;
	static final List<String> MODEL_CALLS = new ArrayList<>();

	@TestConfiguration(proxyBeanMethods = false)
	static class Fakes {

		@Bean
		@Primary
		EmbeddingGenerator fakeEmbeddingGenerator() {
			return (texts, purpose) -> texts.stream().map(QuestionIntegrationTest::vectorOf).toList();
		}

		@Bean
		@Primary
		AnswerGenerator fakeAnswerGenerator() {
			return (question, context, model) -> {
				MODEL_CALLS.add(question);
				return modelAnswer;
			};
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordHasher passwordHasher;

	@Autowired
	private ProcessNextDocumentUseCase processNextDocument;

	private ApiTestSupport api;
	private SeededUser managerA;
	private SeededUser managerB;

	@BeforeEach
	void setUp() {
		modelAnswer = "El IVA vence el 12 [1].";
		MODEL_CALLS.clear();
		jdbcTemplate.update("UPDATE document SET status = 'FAILED' WHERE status IN ('PENDING', 'PROCESSING')");
		api = new ApiTestSupport(mockMvc, jdbcTemplate, passwordHasher);
		managerA = api.insertUser(api.insertCompany(), "MANAGER");
		managerB = api.insertUser(api.insertCompany(), "MANAGER");
	}

	@Test
	void conChunksIdenticosEnDosEmpresas_cadaUnaSoloRecuperaLosSuyos() throws Exception {
		String idA = upload(managerA, "iva-a.txt", "El IVA vence el 12.");
		upload(managerB, "iva-b.txt", "El IVA vence el 12.");
		processAll();

		String body = ask(managerA, "¿Cuándo vence el IVA?");

		assertThat((Boolean) JsonPath.read(body, "$.grounded")).isTrue();
		assertThat(JsonPath.<List<String>>read(body, "$.sources[*].documentId")).containsExactly(idA);
		assertThat((String) JsonPath.read(body, "$.sources[0].filename")).isEqualTo("iva-a.txt");
		assertThat((Integer) JsonPath.read(body, "$.sources[0].ref")).isEqualTo(1);
	}

	@Test
	void documentosPendingOFailedConChunksResiduales_noSeRecuperan() throws Exception {
		String pending = upload(managerA, "pendiente.txt", "IVA pendiente.");
		String failed = upload(managerA, "fallido.txt", "IVA fallido.");
		processAll();
		jdbcTemplate.update("UPDATE document SET status = 'PENDING' WHERE id = ?::uuid", pending);
		jdbcTemplate.update("UPDATE document SET status = 'FAILED' WHERE id = ?::uuid", failed);

		assertNoContext(ask(managerA, "¿Y el IVA?"));
		assertThat(MODEL_CALLS).isEmpty();
	}

	@Test
	void preguntaSinRelacionOSimilitudBajoElMinimo_noInvocaAlModelo() throws Exception {
		upload(managerA, "parcial.txt", "Texto parcial.");
		processAll();

		assertNoContext(ask(managerA, "¿Quién ganó el mundial 2022?"));
		assertNoContext(ask(managerA, "¿Y el IVA?")); // similitud 0,6 con el único documento
		assertThat(MODEL_CALLS).isEmpty();
	}

	@Test
	void respetaTopK() throws Exception {
		for (int i = 0; i < 3; i++) {
			upload(managerA, "iva" + i + ".txt", "IVA número " + i);
		}
		processAll();
		modelAnswer = "Respuesta sin citas.";

		assertThat(JsonPath.<List<Object>>read(ask(managerA, "IVA"), "$.sources")).hasSize(2);
	}

	@Test
	void sinContextoSegunElModelo_respondeGroundedFalse() throws Exception {
		upload(managerA, "iva.txt", "El IVA vence el 12.");
		processAll();
		modelAnswer = "SIN_CONTEXTO";

		assertNoContext(ask(managerA, "¿Cuánto es el IVA?"));
		assertThat(MODEL_CALLS).hasSize(1);
	}

	private static void assertNoContext(String body) {
		assertThat((String) JsonPath.read(body, "$.answer")).isEqualTo(GroundedAnswer.NO_CONTEXT_TEXT);
		assertThat((Boolean) JsonPath.read(body, "$.grounded")).isFalse();
		assertThat(JsonPath.<List<Object>>read(body, "$.sources")).isEmpty();
	}

	private String ask(SeededUser user, String question) throws Exception {
		return ApiTestSupport.body(mockMvc.perform(post("/api/v1/questions")
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(user))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"question\":\"" + question + "\"}"))
				.andExpect(status().isOk())
				.andReturn());
	}

	private String upload(SeededUser user, String filename, String text) throws Exception {
		String body = ApiTestSupport.body(mockMvc.perform(multipart("/api/v1/documents")
				.file(new MockMultipartFile("file", filename, "text/plain", text.getBytes(StandardCharsets.UTF_8)))
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(user)))
				.andExpect(status().isCreated())
				.andReturn());
		return UUID.fromString(JsonPath.read(body, "$.id")).toString();
	}

	private void processAll() {
		while (processNextDocument.execute()) {
			// siguiente
		}
	}

	static float[] vectorOf(String text) {
		float[] vector = new float[768];
		if (text.contains("IVA")) {
			vector[0] = 1f;
		}
		else if (text.contains("parcial")) {
			vector[0] = 0.6f;
			vector[1] = 0.8f;
		}
		else {
			vector[2] = 1f;
		}
		return vector;
	}
}

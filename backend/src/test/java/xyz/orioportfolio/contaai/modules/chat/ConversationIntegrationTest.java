package xyz.orioportfolio.contaai.modules.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.SourceResult;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.AskQuestionUseCase;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.AssistantUnavailableException;
import xyz.orioportfolio.contaai.ApiTestSupport;
import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/** Criterios de aceptación de SPEC 07 contra la aplicación completa, con el motor RAG simulado. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class ConversationIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordHasher passwordHasher;

	@MockitoBean
	private AskQuestionUseCase askQuestion;

	private ApiTestSupport api;
	private String token;

	@BeforeEach
	void setUp() throws Exception {
		api = new ApiTestSupport(mockMvc, jdbcTemplate, passwordHasher);
		token = api.bearerOf(api.insertUser(api.insertCompany(), "MANAGER"));
	}

	@Test
	void flujoCompleto_guardaDosMensajesYSusFuentesYTituloSoloDeLaPrimera() throws Exception {
		when(askQuestion.execute(any())).thenReturn(new AnswerResult("El 12 [1].", true,
				List.of(new SourceResult(1, null, null, "iva.pdf", 2, 0.9, "texto"))));
		String id = start();

		ask(id, "¿Cuándo vence el IVA?")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.sources[0].filename").value("iva.pdf"))
				.andExpect(jsonPath("$.sources[0].relevanceScore").value(0.9));

		assertThat(roles(id)).containsExactly("USER", "ASSISTANT");

		ask(id, "¿Y ganancias?").andExpect(status().isCreated());

		detail(id)
				.andExpect(jsonPath("$.title").value("¿Cuándo vence el IVA?"))
				.andExpect(jsonPath("$.messages.length()").value(4))
				.andExpect(jsonPath("$.messages[0].content").value("¿Cuándo vence el IVA?"))
				.andExpect(jsonPath("$.messages[1].sources[0].relevanceScore").value(0.9))
				.andExpect(jsonPath("$.messages[2].content").value("¿Y ganancias?"));
	}

	@Test
	void elListadoPonePrimeroLaDelMensajeMasReciente() throws Exception {
		when(askQuestion.execute(any())).thenReturn(new AnswerResult("R", false, List.of()));
		String first = start();
		String second = start();

		ask(first, "Hola").andExpect(status().isCreated());

		String body = ApiTestSupport.body(mockMvc.perform(get("/api/v1/conversations")
				.header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andReturn());
		assertThat(JsonPath.<List<String>>read(body, "$.content[*].id")).containsExactly(first, second);
	}

	@Test
	void siFallaElAsistente_responde503YNoDejaMensajes() throws Exception {
		when(askQuestion.execute(any()))
				.thenThrow(new AssistantUnavailableException(new RuntimeException("timeout")));
		String id = start();

		ask(id, "¿IVA?")
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("ASSISTANT_UNAVAILABLE"));

		assertThat(roles(id)).isEmpty();
		detail(id).andExpect(jsonPath("$.title").isEmpty());
	}

	@Test
	void trasEliminarElDocumentoCitado_laFuenteConservaElNombre() throws Exception {
		String uploaded = ApiTestSupport.body(mockMvc.perform(multipart("/api/v1/documents")
				.file(new MockMultipartFile("file", "iva.txt", "text/plain",
						("El IVA vence el 12. " + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8)))
				.header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isCreated())
				.andReturn());
		UUID documentId = UUID.fromString(JsonPath.read(uploaded, "$.id"));
		UUID chunkId = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO document_chunk (id, company_id, document_id, chunk_index, content, token_count, embedding)
				SELECT ?, company_id, id, 0, 'texto', 1, array_fill(0.1, ARRAY[768])::vector
				FROM document WHERE id = ?""", chunkId, documentId);
		when(askQuestion.execute(any())).thenReturn(new AnswerResult("El 12 [1].", true,
				List.of(new SourceResult(1, chunkId, documentId, "iva.txt", null, 0.9, "texto"))));
		String id = start();
		ask(id, "¿IVA?").andExpect(status().isCreated());

		mockMvc.perform(delete("/api/v1/documents/{id}", documentId).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNoContent());

		detail(id)
				.andExpect(jsonPath("$.messages[1].sources[0].filename").value("iva.txt"))
				.andExpect(jsonPath("$.messages[1].sources[0].documentId").isEmpty());
	}

	@Test
	void eliminarLaConversacion_borraMensajesYFuentes() throws Exception {
		when(askQuestion.execute(any())).thenReturn(new AnswerResult("R [1].", true,
				List.of(new SourceResult(1, null, null, "a.pdf", 1, 0.8, "texto"))));
		String id = start();
		ask(id, "¿IVA?").andExpect(status().isCreated());

		mockMvc.perform(delete("/api/v1/conversations/{id}", id).header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isNoContent());

		assertThat(roles(id)).isEmpty();
		assertThat(jdbcTemplate.queryForObject("""
				SELECT count(*) FROM message_source s JOIN message m ON m.id = s.message_id
				WHERE m.conversation_id = ?::uuid""", Integer.class, id)).isZero();
		detail(id).andExpect(status().isNotFound());
	}

	private String start() throws Exception {
		return JsonPath.read(ApiTestSupport.body(mockMvc.perform(post("/api/v1/conversations")
				.header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isCreated())
				.andReturn()), "$.id");
	}

	private ResultActions ask(String id, String question) throws Exception {
		return mockMvc.perform(post("/api/v1/conversations/{id}/messages", id)
				.header(HttpHeaders.AUTHORIZATION, token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"question\":\"" + question + "\"}"));
	}

	private ResultActions detail(String id) throws Exception {
		return mockMvc.perform(get("/api/v1/conversations/{id}", id).header(HttpHeaders.AUTHORIZATION, token));
	}

	private List<String> roles(String id) {
		return jdbcTemplate.queryForList(
				"SELECT role FROM message WHERE conversation_id = ?::uuid ORDER BY created_at", String.class, id);
	}
}

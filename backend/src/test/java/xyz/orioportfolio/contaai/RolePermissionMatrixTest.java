package xyz.orioportfolio.contaai;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.AskQuestionUseCase;
import xyz.orioportfolio.contaai.ApiTestSupport.SeededUser;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/**
 * Matriz de permisos por rol (docs/architecture/permisos.md) contra la aplicación completa, con JWT
 * reales: cada endpoint responde 2xx a los roles permitidos y 403 al resto. El SUPER_ADMIN recibe
 * {@code TENANT_REQUIRED} en los endpoints de empresa; los demás roles, {@code FORBIDDEN}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class RolePermissionMatrixTest {

	private static final List<String> ROLES = List.of("SUPER_ADMIN", "ADMIN", "MANAGER", "USER");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordHasher passwordHasher;

	/** Para que enviar un mensaje no llame al modelo. */
	@MockitoBean
	private AskQuestionUseCase askQuestion;

	/**
	 * Endpoint de la matriz. En la ruta y el body, {@code {companyId}} y {@code {userId}} son una empresa y
	 * un usuario de esa empresa creados para cada caso; {@code {conversationId}} es una conversación de quien
	 * llama; {@code {uuid}} es un valor único.
	 */
	record Endpoint(HttpMethod method, String path, String body, List<String> allowedRoles) {

		@Override
		public String toString() {
			return method + " " + path;
		}
	}

	static Stream<Arguments> matrix() {
		List<String> superAdmin = List.of("SUPER_ADMIN");
		List<String> members = List.of("ADMIN", "MANAGER", "USER");
		List<String> admin = List.of("ADMIN");
		List<Endpoint> endpoints = List.of(
				new Endpoint(HttpMethod.GET, "/api/v1/admin/companies", null, superAdmin),
				new Endpoint(HttpMethod.POST, "/api/v1/admin/companies", """
						{"name":"Matriz {uuid}","admin":{"name":"Admin","email":"admin-{uuid}@matriz.com",
						 "initialPassword":"Inicial123"}}""", superAdmin),
				new Endpoint(HttpMethod.GET, "/api/v1/admin/companies/{companyId}", null, superAdmin),
				new Endpoint(HttpMethod.PATCH, "/api/v1/admin/companies/{companyId}", "{\"name\":\"Editada\"}",
						superAdmin),
				new Endpoint(HttpMethod.POST, "/api/v1/admin/companies/{companyId}/suspend", null, superAdmin),
				new Endpoint(HttpMethod.POST, "/api/v1/admin/companies/{companyId}/activate", null, superAdmin),
				new Endpoint(HttpMethod.GET, "/api/v1/admin/companies/{companyId}/users", null, superAdmin),
				new Endpoint(HttpMethod.POST, "/api/v1/admin/companies/{companyId}/admins", """
						{"name":"Otro admin","email":"admin-{uuid}@matriz.com","initialPassword":"Inicial123"}""",
						superAdmin),
				new Endpoint(HttpMethod.GET, "/api/v1/companies/me", null, members),
				new Endpoint(HttpMethod.PATCH, "/api/v1/companies/me", "{\"legalName\":\"Razón social\"}", admin),
				new Endpoint(HttpMethod.GET, "/api/v1/users", null, admin),
				new Endpoint(HttpMethod.POST, "/api/v1/users", """
						{"name":"Nuevo","email":"user-{uuid}@matriz.com","role":"USER","initialPassword":"Inicial123"}""",
						admin),
				new Endpoint(HttpMethod.GET, "/api/v1/users/{userId}", null, admin),
				new Endpoint(HttpMethod.PATCH, "/api/v1/users/{userId}", "{\"role\":\"MANAGER\"}", admin),
				new Endpoint(HttpMethod.POST, "/api/v1/users/{userId}/disable", null, admin),
				new Endpoint(HttpMethod.POST, "/api/v1/users/{userId}/enable", null, admin),
				new Endpoint(HttpMethod.POST, "/api/v1/users/{userId}/reset-password",
						"{\"newPassword\":\"Nueva12345\"}", admin),
				new Endpoint(HttpMethod.POST, "/api/v1/conversations", "{}", members),
				new Endpoint(HttpMethod.GET, "/api/v1/conversations", null, members),
				new Endpoint(HttpMethod.GET, "/api/v1/conversations/{conversationId}", null, members),
				new Endpoint(HttpMethod.PATCH, "/api/v1/conversations/{conversationId}", "{\"title\":\"Editada\"}",
						members),
				new Endpoint(HttpMethod.DELETE, "/api/v1/conversations/{conversationId}", null, members),
				new Endpoint(HttpMethod.POST, "/api/v1/conversations/{conversationId}/messages",
						"{\"question\":\"¿IVA?\"}", members));

		List<Arguments> cases = new ArrayList<>();
		for (Endpoint endpoint : endpoints) {
			for (String role : ROLES) {
				cases.add(Arguments.of(endpoint, role, endpoint.allowedRoles().contains(role)));
			}
		}
		return cases.stream();
	}

	@ParameterizedTest(name = "{0} como {1} → {2}")
	@MethodSource("matrix")
	void cadaRolRecibe2xxO403(Endpoint endpoint, String role, boolean allowed) throws Exception {
		ApiTestSupport api = new ApiTestSupport(mockMvc, jdbcTemplate, passwordHasher);
		UUID companyId = api.insertCompany();
		SeededUser target = api.insertUser(companyId, "USER");
		SeededUser actor = "SUPER_ADMIN".equals(role) ? api.insertSuperAdmin() : api.insertUser(companyId, role);
		UUID conversationId = UUID.randomUUID();
		if (actor.companyId() != null) {
			jdbcTemplate.update("INSERT INTO conversation (id, company_id, user_id) VALUES (?, ?, ?)", conversationId,
					companyId, actor.id());
		}
		when(askQuestion.execute(any())).thenReturn(new AnswerResult("Respuesta", false, List.of()));

		MvcResult result = mockMvc.perform(build(endpoint, companyId, target.id(), conversationId)
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(actor))).andReturn();

		int status = result.getResponse().getStatus();
		if (allowed) {
			assertThat(status).as(ApiTestSupport.body(result)).isBetween(200, 299);
			return;
		}
		assertThat(status).isEqualTo(403);
		String expectedCode = "SUPER_ADMIN".equals(role) ? "TENANT_REQUIRED" : "FORBIDDEN";
		assertThat((String) JsonPath.read(ApiTestSupport.body(result), "$.code")).isEqualTo(expectedCode);
	}

	private static MockHttpServletRequestBuilder build(Endpoint endpoint, UUID companyId, UUID userId,
			UUID conversationId) {
		String uuid = UUID.randomUUID().toString();
		String path = endpoint.path().replace("{companyId}", companyId.toString()).replace("{userId}",
				userId.toString()).replace("{conversationId}", conversationId.toString());
		MockHttpServletRequestBuilder builder = request(endpoint.method(), path);
		if (endpoint.body() != null) {
			builder.contentType(MediaType.APPLICATION_JSON).content(endpoint.body().replace("{uuid}", uuid));
		}
		return builder;
	}
}

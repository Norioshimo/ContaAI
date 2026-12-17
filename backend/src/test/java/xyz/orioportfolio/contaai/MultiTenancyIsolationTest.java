package xyz.orioportfolio.contaai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.ApiTestSupport.SeededUser;
import xyz.orioportfolio.contaai.modules.documents.DocumentSamples;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/**
 * Aislamiento multiempresa (SPEC 03) contra la aplicación completa y un PostgreSQL real: las empresas
 * A y B tienen cada una su ADMIN, y ninguno puede leer ni modificar usuarios de la otra. Cada módulo
 * nuevo con datos de empresa agrega aquí sus casos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class MultiTenancyIsolationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordHasher passwordHasher;

	private ApiTestSupport api;
	private SeededUser adminA;
	private SeededUser userA;
	private SeededUser adminB;
	private SeededUser userB;
	private String tokenA;

	@BeforeEach
	void setUp() throws Exception {
		api = new ApiTestSupport(mockMvc, jdbcTemplate, passwordHasher);
		UUID companyA = api.insertCompany();
		UUID companyB = api.insertCompany();
		adminA = api.insertUser(companyA, "ADMIN");
		userA = api.insertUser(companyA, "USER");
		adminB = api.insertUser(companyB, "ADMIN");
		userB = api.insertUser(companyB, "USER");
		tokenA = api.bearerOf(adminA);
	}

	@Test
	void usuarioDeA_noVeNiDescargaNiBorraDocumentosDeB() throws Exception {
		MvcResult uploaded = mockMvc.perform(multipart("/api/v1/documents")
				.file(new MockMultipartFile("file", "Contrato B.pdf", "application/pdf",
						DocumentSamples.pdf("empresa B " + UUID.randomUUID())))
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(adminB)))
				.andExpect(status().isCreated())
				.andReturn();
		String documentB = JsonPath.read(ApiTestSupport.body(uploaded), "$.id");

		for (String token : List.of(tokenA, api.bearerOf(userA))) {
			mockMvc.perform(get("/api/v1/documents/{id}", documentB).header(HttpHeaders.AUTHORIZATION, token))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
			mockMvc.perform(get("/api/v1/documents/{id}/download", documentB).header(HttpHeaders.AUTHORIZATION, token))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
		}
		mockMvc.perform(delete("/api/v1/documents/{id}", documentB).header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));

		MvcResult listA = mockMvc.perform(get("/api/v1/documents?size=100").header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isOk())
				.andReturn();
		List<String> idsA = JsonPath.read(ApiTestSupport.body(listA), "$.content[*].id");
		assertThat(idsA).doesNotContain(documentB);

		mockMvc.perform(get("/api/v1/documents/{id}", documentB).header(HttpHeaders.AUTHORIZATION, api.bearerOf(userB)))
				.andExpect(status().isOk());
	}

	@Test
	void dashboardDeA_noCambiaAlCargarDocumentosNiConversarEnB() throws Exception {
		String before = stats(tokenA);

		mockMvc.perform(multipart("/api/v1/documents")
				.file(new MockMultipartFile("file", "Balance B.pdf", "application/pdf",
						DocumentSamples.pdf("empresa B " + UUID.randomUUID())))
				.header(HttpHeaders.AUTHORIZATION, api.bearerOf(adminB)))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/v1/conversations").header(HttpHeaders.AUTHORIZATION, api.bearerOf(userB)))
				.andExpect(status().isCreated());

		assertThat(stats(tokenA)).isEqualTo(before);
		assertThat((int) JsonPath.read(stats(api.bearerOf(adminB)), "$.documents.total")).isEqualTo(1);
	}

	private String stats(String token) throws Exception {
		return ApiTestSupport.body(mockMvc.perform(get("/api/v1/stats").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isOk())
				.andReturn());
	}

	@Test
	void conversaciones_soloLasAccedeSuDueno() throws Exception {
		SeededUser otherA = api.insertUser(userA.companyId(), "USER");
		String owner = api.bearerOf(userA);
		String id = JsonPath.read(ApiTestSupport.body(mockMvc
				.perform(post("/api/v1/conversations").header(HttpHeaders.AUTHORIZATION, owner))
				.andExpect(status().isCreated())
				.andReturn()), "$.id");

		// Otro usuario y el ADMIN de la misma empresa, y el usuario de otra empresa.
		for (String token : List.of(api.bearerOf(otherA), tokenA, api.bearerOf(userB))) {
			mockMvc.perform(get("/api/v1/conversations/{id}", id).header(HttpHeaders.AUTHORIZATION, token))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));
			mockMvc.perform(patch("/api/v1/conversations/{id}", id).header(HttpHeaders.AUTHORIZATION, token)
					.contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Hackeado\"}"))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));
			mockMvc.perform(delete("/api/v1/conversations/{id}", id).header(HttpHeaders.AUTHORIZATION, token))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));
			mockMvc.perform(post("/api/v1/conversations/{id}/messages", id).header(HttpHeaders.AUTHORIZATION, token)
					.contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"¿IVA?\"}"))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));
			mockMvc.perform(get("/api/v1/conversations").header(HttpHeaders.AUTHORIZATION, token))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.totalElements").value(0));
		}

		mockMvc.perform(get("/api/v1/conversations/{id}", id).header(HttpHeaders.AUTHORIZATION, owner))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").isEmpty())
				.andExpect(jsonPath("$.messages").isEmpty());
	}

	@Test
	void adminDeA_leerUsuarioDeB_responde404() throws Exception {
		mockMvc.perform(get("/api/v1/users/{id}", userB.id()).header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
		mockMvc.perform(get("/api/v1/users/{id}", userA.id()).header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isOk());
	}

	@Test
	void adminDeA_editarUsuarioDeB_responde404YNoLoCambia() throws Exception {
		mockMvc.perform(patch("/api/v1/users/{id}", userB.id()).header(HttpHeaders.AUTHORIZATION, tokenA)
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Hackeado\",\"role\":\"ADMIN\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));

		assertThat(jdbcTemplate.queryForMap("SELECT name, role FROM app_user WHERE id = ?", userB.id()))
				.containsEntry("name", "Usuario USER").containsEntry("role", "USER");
	}

	@Test
	void adminDeA_deshabilitarHabilitarYResetearUsuarioDeB_responde404() throws Exception {
		mockMvc.perform(post("/api/v1/users/{id}/disable", userB.id()).header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/users/{id}/enable", userB.id()).header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/v1/users/{id}/reset-password", userB.id()).header(HttpHeaders.AUTHORIZATION, tokenA)
				.contentType(MediaType.APPLICATION_JSON).content("{\"newPassword\":\"Nueva12345\"}"))
				.andExpect(status().isNotFound());

		assertThat(jdbcTemplate.queryForMap("SELECT status, must_change_password FROM app_user WHERE id = ?",
				userB.id())).containsEntry("status", "ACTIVE").containsEntry("must_change_password", false);
		api.login(userB.email(), ApiTestSupport.PASSWORD).andExpect(status().isOk());
	}

	@Test
	void listadoDelAdminDeA_noIncluyeUsuariosDeB() throws Exception {
		MvcResult result = mockMvc.perform(get("/api/v1/users?size=100").header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isOk())
				.andReturn();

		List<String> ids = JsonPath.read(ApiTestSupport.body(result), "$.content[*].id");
		assertThat(ids).containsExactlyInAnyOrder(adminA.id().toString(), userA.id().toString());
	}

	@Test
	void companiesMe_devuelveLaEmpresaDelJwt() throws Exception {
		mockMvc.perform(get("/api/v1/companies/me").header(HttpHeaders.AUTHORIZATION, api.bearerOf(userB)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(userB.companyId().toString()));
	}

	@Test
	void elCompanyIdDelBodySeIgnora() throws Exception {
		String email = "nuevo-" + UUID.randomUUID() + "@test.com";

		mockMvc.perform(post("/api/v1/users").header(HttpHeaders.AUTHORIZATION, tokenA)
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"name":"Nuevo","email":"%s","role":"USER","initialPassword":"Inicial123","companyId":"%s"}
						""".formatted(email, adminB.companyId())))
				.andExpect(status().isCreated());

		assertThat(jdbcTemplate.queryForObject("SELECT company_id FROM app_user WHERE email = ?", UUID.class, email))
				.isEqualTo(adminA.companyId());

		mockMvc.perform(patch("/api/v1/companies/me").header(HttpHeaders.AUTHORIZATION, tokenA)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Empresa A editada\",\"companyId\":\"%s\"}".formatted(adminB.companyId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(adminA.companyId().toString()));
		assertThat(jdbcTemplate.queryForObject("SELECT name FROM company WHERE id = ?", String.class,
				adminB.companyId())).isEqualTo("Empresa " + adminB.companyId());
	}

	@Test
	void adminQueSeDeshabilitaASiMismo_responde409() throws Exception {
		mockMvc.perform(post("/api/v1/users/{id}/disable", adminA.id()).header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("USER_SELF_MODIFICATION"));
		mockMvc.perform(patch("/api/v1/users/{id}", adminA.id()).header(HttpHeaders.AUTHORIZATION, tokenA)
				.contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"USER\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("USER_SELF_MODIFICATION"));
	}

	@Test
	void superAdminCreaEmpresaConSuAdminYElAdminDebeCambiarLaContrasena() throws Exception {
		String superAdmin = api.bearerOf(api.insertSuperAdmin());
		String adminEmail = "admin-" + UUID.randomUUID() + "@nueva.com";

		MvcResult created = mockMvc.perform(post("/api/v1/admin/companies").header(HttpHeaders.AUTHORIZATION, superAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"name":"Nueva","admin":{"name":"Admin","email":"%s","initialPassword":"Inicial123"}}
						""".formatted(adminEmail)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("ACTIVE"))
				.andExpect(jsonPath("$.userCount").value(1))
				.andReturn();
		String companyId = JsonPath.read(ApiTestSupport.body(created), "$.id");

		api.login(adminEmail, "Inicial123")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.role").value("ADMIN"))
				.andExpect(jsonPath("$.user.companyId").value(companyId))
				.andExpect(jsonPath("$.user.mustChangePassword").value(true));
	}

	@Test
	void siElEmailDelAdminEstaRepetido_laEmpresaNoSeCrea() throws Exception {
		String superAdmin = api.bearerOf(api.insertSuperAdmin());
		String name = "Duplicada " + UUID.randomUUID();

		mockMvc.perform(post("/api/v1/admin/companies").header(HttpHeaders.AUTHORIZATION, superAdmin)
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"name":"%s","admin":{"name":"Admin","email":"%s","initialPassword":"Inicial123"}}
						""".formatted(name, adminA.email().toUpperCase())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("USER_EMAIL_ALREADY_EXISTS"));

		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM company WHERE name = ?", Integer.class, name))
				.isZero();
	}

	@Test
	void trasSuspenderLaEmpresa_susUsuariosNoPuedenHacerLoginNiRefresh() throws Exception {
		MvcResult session = api.login(userA.email(), ApiTestSupport.PASSWORD).andExpect(status().isOk()).andReturn();
		String refreshToken = ApiTestSupport.refreshCookie(session);
		String superAdmin = api.bearerOf(api.insertSuperAdmin());

		mockMvc.perform(post("/api/v1/admin/companies/{id}/suspend", userA.companyId())
				.header(HttpHeaders.AUTHORIZATION, superAdmin))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUSPENDED"));

		api.refresh(refreshToken).andExpect(status().isUnauthorized());
		api.login(userA.email(), ApiTestSupport.PASSWORD).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
		api.login(adminB.email(), ApiTestSupport.PASSWORD).andExpect(status().isOk());

		mockMvc.perform(post("/api/v1/admin/companies/{id}/activate", userA.companyId())
				.header(HttpHeaders.AUTHORIZATION, superAdmin))
				.andExpect(status().isOk());
		api.login(userA.email(), ApiTestSupport.PASSWORD).andExpect(status().isOk());
	}

	@Test
	void trasDeshabilitarUnUsuario_suRefreshTokenDejaDeServir() throws Exception {
		String refreshToken = ApiTestSupport.refreshCookie(
				api.login(userA.email(), ApiTestSupport.PASSWORD).andExpect(status().isOk()).andReturn());

		mockMvc.perform(post("/api/v1/users/{id}/disable", userA.id()).header(HttpHeaders.AUTHORIZATION, tokenA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DISABLED"));

		api.refresh(refreshToken).andExpect(status().isUnauthorized());
		api.login(userA.email(), ApiTestSupport.PASSWORD).andExpect(status().isUnauthorized());
	}
}

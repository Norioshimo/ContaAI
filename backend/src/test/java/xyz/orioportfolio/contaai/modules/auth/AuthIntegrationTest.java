package xyz.orioportfolio.contaai.modules.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.TestcontainersConfig;
import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/**
 * Criterios de aceptación de SPEC 02 contra la aplicación completa y un PostgreSQL real.
 * Cada prueba crea sus propios usuarios; el super-admin semilla solo se usa sin cambiar su contraseña.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class AuthIntegrationTest {

	private static final String SEED_EMAIL = "superadmin@contaai.local";
	private static final String SEED_PASSWORD = "CambiarEsta2026";
	private static final String PASSWORD = "Secreta123";
	private static final Pattern REFRESH_COOKIE = Pattern.compile("refresh_token=([^;]*)");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordHasher passwordHasher;

	@Test
	void loginDelSuperAdminSemilla_devuelveTokenYCookieYExigeCambiarContrasena() throws Exception {
		login(SEED_EMAIL, SEED_PASSWORD)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.expiresIn").value(900))
				.andExpect(jsonPath("$.user.email").value(SEED_EMAIL))
				.andExpect(jsonPath("$.user.role").value("SUPER_ADMIN"))
				.andExpect(jsonPath("$.user.companyId").isEmpty())
				.andExpect(jsonPath("$.user.mustChangePassword").value(true))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
						containsString("refresh_token="),
						containsString("HttpOnly"),
						containsString("SameSite=Lax"),
						containsString("Path=/api/v1/auth"))));
	}

	@Test
	void conPwd_unaRutaProtegidaFueraDeLaListaResponde403() throws Exception {
		String accessToken = accessToken(login(SEED_EMAIL, SEED_PASSWORD).andReturn());
		assertThat(claims(accessToken)).contains("\"pwd\":true");

		mockMvc.perform(get("/api/v1/companies").header(HttpHeaders.AUTHORIZATION, bearer(accessToken)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
		mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(accessToken)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mustChangePassword").value(true));
	}

	@Test
	void trasChangePasswordYRefresh_elNuevoAccessTokenNoTienePwd() throws Exception {
		String email = createUser("ACTIVE", "ACTIVE", true);
		MvcResult loginResult = login(email, PASSWORD).andExpect(status().isOk()).andReturn();
		String accessToken = accessToken(loginResult);
		String refreshToken = refreshCookie(loginResult);
		assertThat(claims(accessToken)).contains("\"pwd\":true");

		mockMvc.perform(post("/api/v1/auth/change-password")
				.header(HttpHeaders.AUTHORIZATION, bearer(accessToken))
				.cookie(new Cookie("refresh_token", refreshToken))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"Nueva12345\"}"))
				.andExpect(status().isNoContent());

		MvcResult refreshResult = refresh(refreshToken).andExpect(status().isOk())
				.andExpect(jsonPath("$.user.mustChangePassword").value(false))
				.andReturn();
		String newAccessToken = accessToken(refreshResult);
		assertThat(claims(newAccessToken)).doesNotContain("\"pwd\"");

		mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(newAccessToken)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.companyName").value(org.hamcrest.Matchers.startsWith("Empresa ")))
				.andExpect(jsonPath("$.mustChangePassword").value(false));
		login(email, "Nueva12345").andExpect(status().isOk());
		login(email, PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void changePassword_cierraLasDemasSesionesYConservaLaActual() throws Exception {
		String email = createUser("ACTIVE", "ACTIVE", false);
		MvcResult sessionA = login(email, PASSWORD).andReturn();
		MvcResult sessionB = login(email, PASSWORD).andReturn();

		mockMvc.perform(post("/api/v1/auth/change-password")
				.header(HttpHeaders.AUTHORIZATION, bearer(accessToken(sessionA)))
				.cookie(new Cookie("refresh_token", refreshCookie(sessionA)))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"Nueva12345\"}"))
				.andExpect(status().isNoContent());

		refresh(refreshCookie(sessionA)).andExpect(status().isOk());
		refresh(refreshCookie(sessionB)).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void emailInexistenteYContrasenaIncorrecta_devuelvenElMismo401() throws Exception {
		String email = createUser("ACTIVE", "ACTIVE", false);

		String unknown = login("nadie-" + UUID.randomUUID() + "@acme.com", PASSWORD)
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
		String wrongPassword = login(email, "Incorrecta1")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

		String detail = JsonPath.read(unknown, "$.detail");
		assertThat(detail).isEqualTo("Credenciales inválidas");
		assertThat((String) JsonPath.read(wrongPassword, "$.detail")).isEqualTo(detail);
	}

	@Test
	void usuarioDeshabilitado_devuelve401InvalidCredentials() throws Exception {
		String email = createUser("ACTIVE", "DISABLED", false);

		login(email, PASSWORD).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Credenciales inválidas"));
	}

	@Test
	void usuarioDeEmpresaSuspendida_devuelve401InvalidCredentials() throws Exception {
		String email = createUser("SUSPENDED", "ACTIVE", false);

		login(email, PASSWORD).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Credenciales inválidas"));
	}

	@Test
	void refreshTokenYaRotado_devuelve401InvalidRefreshToken() throws Exception {
		String email = createUser("ACTIVE", "ACTIVE", false);
		String first = refreshCookie(login(email, PASSWORD).andReturn());

		String second = refreshCookie(refresh(first).andExpect(status().isOk()).andReturn());
		assertThat(second).isNotEqualTo(first);

		refresh(first).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
		refresh(second).andExpect(status().isOk());
	}

	@Test
	void trasLogout_elRefreshTokenAnteriorDevuelve401() throws Exception {
		String email = createUser("ACTIVE", "ACTIVE", false);
		String refreshToken = refreshCookie(login(email, PASSWORD).andReturn());

		mockMvc.perform(post("/api/v1/auth/logout").cookie(new Cookie("refresh_token", refreshToken)))
				.andExpect(status().isNoContent())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

		refresh(refreshToken).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void refreshSinCookie_devuelve401InvalidRefreshToken() throws Exception {
		mockMvc.perform(post("/api/v1/auth/refresh"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
	}

	@Test
	void laTablaRefreshTokenGuardaSoloElHash() throws Exception {
		String email = createUser("ACTIVE", "ACTIVE", false);
		String refreshToken = refreshCookie(login(email, PASSWORD).andReturn());

		List<String> hashes = jdbcTemplate.queryForList("""
				SELECT t.token_hash FROM refresh_token t JOIN app_user u ON u.id = t.user_id
				WHERE u.email = ?""", String.class, email);

		assertThat(hashes).hasSize(1);
		assertThat(hashes.get(0)).matches("[0-9a-f]{64}").isNotEqualTo(refreshToken);
		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM refresh_token WHERE token_hash = ?",
				Integer.class, refreshToken)).isZero();
	}

	@Test
	void sinAuthorization_unaRutaProtegidaDevuelve401ProblemDetail() throws Exception {
		mockMvc.perform(get("/api/v1/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
		mockMvc.perform(get("/api/v1/companies"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void jwtInvalido_devuelve401Unauthorized() throws Exception {
		mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer no.es.un-jwt"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void elEmailNoDistingueMayusculas() throws Exception {
		String email = createUser("ACTIVE", "ACTIVE", false);

		login(email.toUpperCase(), PASSWORD).andExpect(status().isOk());
		login("SuperAdmin@ContaAI.LOCAL", SEED_PASSWORD).andExpect(status().isOk())
				.andExpect(jsonPath("$.user.email").value(SEED_EMAIL));
	}

	@Test
	void healthEsPublico() throws Exception {
		mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}

	// --- helpers ---

	/** Crea una empresa y un usuario ADMIN con la contraseña {@link #PASSWORD}; devuelve su email. */
	private String createUser(String companyStatus, String userStatus, boolean mustChangePassword) {
		UUID companyId = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO company (id, name, status) VALUES (?, ?, ?)", companyId,
				"Empresa " + companyId, companyStatus);
		String email = "Usuario-" + UUID.randomUUID() + "@Acme.com";
		jdbcTemplate.update("""
				INSERT INTO app_user (company_id, name, email, password_hash, role, status, must_change_password)
				VALUES (?, 'Usuario', ?, ?, 'ADMIN', ?, ?)""", companyId, email, passwordHasher.hash(PASSWORD),
				userStatus, mustChangePassword);
		return email;
	}

	private ResultActions login(String email, String password) throws Exception {
		return mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
	}

	private ResultActions refresh(String refreshToken) throws Exception {
		return mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", refreshToken)));
	}

	private static String accessToken(MvcResult result) throws Exception {
		return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.accessToken");
	}

	private static String refreshCookie(MvcResult result) {
		String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
		assertThat(setCookie).isNotNull();
		Matcher matcher = REFRESH_COOKIE.matcher(setCookie);
		assertThat(matcher.find()).isTrue();
		return matcher.group(1);
	}

	/** Payload del JWT decodificado (JSON). */
	private static String claims(String jwt) {
		return new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[1]), StandardCharsets.UTF_8);
	}

	private static String bearer(String accessToken) {
		return "Bearer " + accessToken;
	}
}

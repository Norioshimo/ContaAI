package xyz.orioportfolio.contaai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.http.Cookie;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import xyz.orioportfolio.contaai.modules.users.domain.port.PasswordHasher;

/**
 * Ayudas para las pruebas de integración contra la API completa: siembra empresas y usuarios por SQL
 * (sin cambio de contraseña pendiente) e inicia sesión por la API para obtener access tokens reales.
 */
public final class ApiTestSupport {

	public static final String PASSWORD = "Secreta123";
	private static final Pattern REFRESH_COOKIE = Pattern.compile("refresh_token=([^;]*)");

	private final MockMvc mockMvc;
	private final JdbcTemplate jdbcTemplate;
	private final PasswordHasher passwordHasher;

	public ApiTestSupport(MockMvc mockMvc, JdbcTemplate jdbcTemplate, PasswordHasher passwordHasher) {
		this.mockMvc = mockMvc;
		this.jdbcTemplate = jdbcTemplate;
		this.passwordHasher = passwordHasher;
	}

	/** Usuario sembrado, con el email que usa para iniciar sesión. */
	public record SeededUser(UUID id, UUID companyId, String email) {
	}

	public UUID insertCompany() {
		UUID companyId = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO company (id, name) VALUES (?, ?)", companyId, "Empresa " + companyId);
		return companyId;
	}

	/** Usuario ACTIVE con la contraseña {@link #PASSWORD} y sin cambio obligatorio. */
	public SeededUser insertUser(UUID companyId, String role) {
		UUID id = UUID.randomUUID();
		String email = role.toLowerCase() + "-" + id + "@test.com";
		jdbcTemplate.update("""
				INSERT INTO app_user (id, company_id, name, email, password_hash, role, status, must_change_password)
				VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', false)""", id, companyId, "Usuario " + role, email,
				passwordHasher.hash(PASSWORD), role);
		return new SeededUser(id, companyId, email);
	}

	/** SUPER_ADMIN propio de la prueba (sin empresa), para no cambiar la contraseña del semilla. */
	public SeededUser insertSuperAdmin() {
		UUID id = UUID.randomUUID();
		String email = "super-" + id + "@test.com";
		jdbcTemplate.update("""
				INSERT INTO app_user (id, name, email, password_hash, role, status, must_change_password)
				VALUES (?, 'Super Admin', ?, ?, 'SUPER_ADMIN', 'ACTIVE', false)""", id, email,
				passwordHasher.hash(PASSWORD));
		return new SeededUser(id, null, email);
	}

	public ResultActions login(String email, String password) throws Exception {
		return mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
	}

	public ResultActions refresh(String refreshToken) throws Exception {
		return mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", refreshToken)));
	}

	/** Inicia sesión con {@link #PASSWORD} y devuelve el header Authorization. */
	public String bearerOf(SeededUser user) throws Exception {
		return bearer(login(user.email(), PASSWORD).andExpect(status().isOk()).andReturn());
	}

	public static String bearer(MvcResult loginResult) throws Exception {
		return "Bearer " + JsonPath.read(body(loginResult), "$.accessToken");
	}

	public static String refreshCookie(MvcResult result) {
		String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
		assertThat(setCookie).isNotNull();
		Matcher matcher = REFRESH_COOKIE.matcher(setCookie);
		assertThat(matcher.find()).isTrue();
		return matcher.group(1);
	}

	public static String body(MvcResult result) throws Exception {
		return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
	}
}

package xyz.orioportfolio.contaai.shared.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import xyz.orioportfolio.contaai.TestcontainersConfig;

@SpringBootTest(properties = "app.cors.allowed-origins=http://localhost:5173")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class CorsIntegrationTest {

	private static final String ORIGIN = "http://localhost:5173";

	@Autowired
	private MockMvc mockMvc;

	/** Sin estas cabeceras el navegador oculta el 401 y el frontend no puede renovar la sesión. */
	@Test
	void unauthorizedResponsesFromSecurityFiltersCarryCorsHeaders() throws Exception {
		mockMvc.perform(get("/api/v1/users")
						.header(HttpHeaders.ORIGIN, ORIGIN)
						.header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGIN))
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
	}
}

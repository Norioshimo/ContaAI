package xyz.orioportfolio.contaai.modules.companies.presentation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import xyz.orioportfolio.contaai.modules.companies.application.command.UpdateCompanyCommand;
import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.result.CompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyByIdUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.UpdateCompanyUseCase;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;
import xyz.orioportfolio.contaai.shared.security.TenantContext;

@WebMvcTest(CompanyController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, CurrentUserProvider.class, TenantContext.class })
class CompanyControllerTest {

	private static final UUID COMPANY_ID = UUID.randomUUID();

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private GetCompanyByIdUseCase getCompanyById;
	@MockitoBean
	private UpdateCompanyUseCase updateCompany;

	@Test
	void me_cualquierMiembro_veSuEmpresa() throws Exception {
		when(getCompanyById.execute(COMPANY_ID)).thenReturn(
				new CompanyResult(COMPANY_ID, "Acme", "Acme S.A.", "20123456789", "ACTIVE", true));

		for (String role : new String[] { "ADMIN", "MANAGER", "USER" }) {
			mockMvc.perform(get("/api/v1/companies/me").with(as(role)))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.id").value(COMPANY_ID.toString()))
					.andExpect(jsonPath("$.taxIdentifier").value("20123456789"))
					.andExpect(jsonPath("$.userCount").doesNotExist());
		}
	}

	@Test
	void me_superAdmin_responde403TenantRequired() throws Exception {
		mockMvc.perform(get("/api/v1/companies/me").with(superAdmin()))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("TENANT_REQUIRED"));
		verifyNoInteractions(getCompanyById);
	}

	@Test
	void updateMe_admin_editaSuEmpresaSinTocarElIdentificadorFiscal() throws Exception {
		when(updateCompany.execute(any())).thenReturn(new AdminCompanyResult(COMPANY_ID, "Acme Perú", "Acme S.A.",
				"20123456789", "ACTIVE", 3, Instant.parse("2026-01-01T00:00:00Z")));

		mockMvc.perform(patch("/api/v1/companies/me").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Acme Perú\",\"taxIdentifier\":\"99999999999\",\"companyId\":\"%s\"}"
						.formatted(UUID.randomUUID())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Acme Perú"));
		verify(updateCompany).execute(new UpdateCompanyCommand(COMPANY_ID, "Acme Perú", null, null));
	}

	@Test
	void updateMe_nombreLargo_responde400() throws Exception {
		mockMvc.perform(patch("/api/v1/companies/me").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"%s\"}".formatted("x".repeat(151))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists());
		verifyNoInteractions(updateCompany);
	}

	@Test
	void updateMe_manager_responde403() throws Exception {
		mockMvc.perform(patch("/api/v1/companies/me").with(as("MANAGER")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Otra\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		verifyNoInteractions(updateCompany);
	}

	/** jwt() no pasa por el JwtAuthenticationConverter de la app: la autoridad ROLE_ se pone a mano. */
	private static JwtRequestPostProcessor as(String role) {
		return jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString()).claim("role", role)
				.claim("cid", COMPANY_ID.toString()))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private static JwtRequestPostProcessor superAdmin() {
		return jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString()).claim("role", "SUPER_ADMIN"))
				.authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
	}
}

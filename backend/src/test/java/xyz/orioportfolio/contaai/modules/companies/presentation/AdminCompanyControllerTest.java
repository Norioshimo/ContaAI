package xyz.orioportfolio.contaai.modules.companies.presentation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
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

import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyAdminCommand;
import xyz.orioportfolio.contaai.modules.companies.application.command.CreateCompanyCommand;
import xyz.orioportfolio.contaai.modules.companies.application.command.UpdateCompanyCommand;
import xyz.orioportfolio.contaai.modules.companies.application.query.ListCompaniesQuery;
import xyz.orioportfolio.contaai.modules.companies.application.result.AdminCompanyResult;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.ActivateCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.CreateCompanyAdminUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.CreateCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetAdminCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.GetCompanyUsersUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.ListCompaniesUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.SuspendCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.application.usecase.UpdateCompanyUseCase;
import xyz.orioportfolio.contaai.modules.companies.domain.exception.CompanyNotFoundException;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserEmailAlreadyExistsException;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@WebMvcTest(AdminCompanyController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, CurrentUserProvider.class })
class AdminCompanyControllerTest {

	private static final UUID COMPANY_ID = UUID.randomUUID();
	private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
	private static final AdminCompanyResult COMPANY = new AdminCompanyResult(COMPANY_ID, "Acme", "Acme S.A.",
			"20123456789", "ACTIVE", 3, CREATED_AT);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ListCompaniesUseCase listCompanies;
	@MockitoBean
	private CreateCompanyUseCase createCompany;
	@MockitoBean
	private GetAdminCompanyUseCase getAdminCompany;
	@MockitoBean
	private UpdateCompanyUseCase updateCompany;
	@MockitoBean
	private SuspendCompanyUseCase suspendCompany;
	@MockitoBean
	private ActivateCompanyUseCase activateCompany;
	@MockitoBean
	private GetCompanyUsersUseCase getCompanyUsers;
	@MockitoBean
	private CreateCompanyAdminUseCase createCompanyAdmin;

	@Test
	void list_devuelvePaginaConCantidadDeUsuarios() throws Exception {
		PageQuery page = new PageQuery(0, 20);
		when(listCompanies.execute(new ListCompaniesQuery("acme", page)))
				.thenReturn(PageResult.of(List.of(COMPANY), page, 1));

		mockMvc.perform(get("/api/v1/admin/companies?q=acme").with(superAdmin()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(COMPANY_ID.toString()))
				.andExpect(jsonPath("$.content[0].userCount").value(3))
				.andExpect(jsonPath("$.content[0].createdAt").exists())
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.totalPages").value(1));
	}

	@Test
	void create_valido_responde201() throws Exception {
		when(createCompany.execute(any())).thenReturn(COMPANY);

		mockMvc.perform(post("/api/v1/admin/companies").with(superAdmin()).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Acme","legalName":"Acme S.A.","taxIdentifier":"20123456789",
						 "admin":{"name":"Ana","email":"ana@acme.com","initialPassword":"inicial123"}}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(COMPANY_ID.toString()));
		verify(createCompany).execute(new CreateCompanyCommand("Acme", "Acme S.A.", "20123456789", "Ana",
				"ana@acme.com", "inicial123"));
	}

	@Test
	void create_sinAdminOConCamposInvalidos_responde400() throws Exception {
		mockMvc.perform(post("/api/v1/admin/companies").with(superAdmin()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"\",\"taxIdentifier\":\"%s\"}".formatted("1".repeat(31))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.taxIdentifier").exists())
				.andExpect(jsonPath("$.errors.admin").exists());

		mockMvc.perform(post("/api/v1/admin/companies").with(superAdmin()).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Acme","admin":{"name":"Ana","email":"no-es-email","initialPassword":"solotexto"}}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors['admin.email']").exists())
				.andExpect(jsonPath("$.errors['admin.initialPassword']").exists());
		verifyNoInteractions(createCompany);
	}

	@Test
	void create_emailDelAdminRepetido_responde409() throws Exception {
		when(createCompany.execute(any())).thenThrow(new UserEmailAlreadyExistsException("ana@acme.com"));

		mockMvc.perform(post("/api/v1/admin/companies").with(superAdmin()).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Acme","admin":{"name":"Ana","email":"ana@acme.com","initialPassword":"inicial123"}}
						"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("USER_EMAIL_ALREADY_EXISTS"));
	}

	@Test
	void get_inexistente_responde404() throws Exception {
		when(getAdminCompany.execute(COMPANY_ID)).thenThrow(new CompanyNotFoundException(COMPANY_ID));

		mockMvc.perform(get("/api/v1/admin/companies/{id}", COMPANY_ID).with(superAdmin()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("COMPANY_NOT_FOUND"));
	}

	@Test
	void update_parcial() throws Exception {
		when(updateCompany.execute(any())).thenReturn(COMPANY);

		mockMvc.perform(patch("/api/v1/admin/companies/{id}", COMPANY_ID).with(superAdmin())
				.contentType(MediaType.APPLICATION_JSON).content("{\"taxIdentifier\":\"20123456789\"}"))
				.andExpect(status().isOk());
		verify(updateCompany).execute(new UpdateCompanyCommand(COMPANY_ID, null, null, "20123456789"));
	}

	@Test
	void suspendYActivate() throws Exception {
		when(suspendCompany.execute(COMPANY_ID)).thenReturn(new AdminCompanyResult(COMPANY_ID, "Acme", null, null,
				"SUSPENDED", 3, CREATED_AT));
		when(activateCompany.execute(COMPANY_ID)).thenReturn(COMPANY);

		mockMvc.perform(post("/api/v1/admin/companies/{id}/suspend", COMPANY_ID).with(superAdmin()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUSPENDED"));
		mockMvc.perform(post("/api/v1/admin/companies/{id}/activate", COMPANY_ID).with(superAdmin()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void users_devuelveElResumen() throws Exception {
		when(getCompanyUsers.execute(COMPANY_ID)).thenReturn(List.of(new UserResult(UUID.randomUUID(), COMPANY_ID,
				"Ana", "ana@acme.com", "ADMIN", "ACTIVE", false, CREATED_AT)));

		mockMvc.perform(get("/api/v1/admin/companies/{id}/users", COMPANY_ID).with(superAdmin()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].email").value("ana@acme.com"))
				.andExpect(jsonPath("$[0].role").value("ADMIN"))
				.andExpect(jsonPath("$[0].mustChangePassword").doesNotExist());
	}

	@Test
	void createAdmin_responde201() throws Exception {
		when(createCompanyAdmin.execute(new CreateCompanyAdminCommand(COMPANY_ID, "Beto", "beto@acme.com",
				"inicial123"))).thenReturn(new UserResult(UUID.randomUUID(), COMPANY_ID, "Beto", "beto@acme.com",
						"ADMIN", "ACTIVE", true, CREATED_AT));

		mockMvc.perform(post("/api/v1/admin/companies/{id}/admins", COMPANY_ID).with(superAdmin())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Beto\",\"email\":\"beto@acme.com\",\"initialPassword\":\"inicial123\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("ADMIN"))
				.andExpect(jsonPath("$.mustChangePassword").value(true));
	}

	@Test
	void admin_responde403Forbidden() throws Exception {
		mockMvc.perform(get("/api/v1/admin/companies").with(jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString())
				.claim("role", "ADMIN").claim("cid", COMPANY_ID.toString()))
				.authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		verifyNoInteractions(listCompanies);
	}

	/** jwt() no pasa por el JwtAuthenticationConverter de la app: la autoridad ROLE_ se pone a mano. */
	private static JwtRequestPostProcessor superAdmin() {
		return jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString()).claim("role", "SUPER_ADMIN"))
				.authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
	}
}

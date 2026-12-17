package xyz.orioportfolio.contaai.modules.users.presentation;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import xyz.orioportfolio.contaai.modules.users.application.command.CreateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.command.DisableUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.command.ResetUserPasswordCommand;
import xyz.orioportfolio.contaai.modules.users.application.command.UpdateUserCommand;
import xyz.orioportfolio.contaai.modules.users.application.query.ListUsersQuery;
import xyz.orioportfolio.contaai.modules.users.application.query.UserRef;
import xyz.orioportfolio.contaai.modules.users.application.result.UserResult;
import xyz.orioportfolio.contaai.modules.users.application.usecase.CreateUserUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.DisableUserUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.EnableUserUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserByIdUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ListUsersUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.ResetUserPasswordUseCase;
import xyz.orioportfolio.contaai.modules.users.application.usecase.UpdateUserUseCase;
import xyz.orioportfolio.contaai.modules.users.domain.exception.SelfModificationNotAllowedException;
import xyz.orioportfolio.contaai.modules.users.domain.exception.UserNotFoundException;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;
import xyz.orioportfolio.contaai.shared.security.TenantContext;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

@WebMvcTest(UserController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, CurrentUserProvider.class, TenantContext.class })
class UserControllerTest {

	private static final UUID ADMIN_ID = UUID.randomUUID();
	private static final UUID COMPANY_ID = UUID.randomUUID();
	private static final UUID USER_ID = UUID.randomUUID();
	private static final UserResult USER = new UserResult(USER_ID, COMPANY_ID, "Luis", "luis@acme.com", "USER",
			"ACTIVE", true, Instant.parse("2026-06-01T10:00:00Z"));

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ListUsersUseCase listUsers;
	@MockitoBean
	private CreateUserUseCase createUser;
	@MockitoBean
	private GetUserByIdUseCase getUserById;
	@MockitoBean
	private UpdateUserUseCase updateUser;
	@MockitoBean
	private DisableUserUseCase disableUser;
	@MockitoBean
	private EnableUserUseCase enableUser;
	@MockitoBean
	private ResetUserPasswordUseCase resetUserPassword;

	@Test
	void list_usaLaEmpresaDelJwtYDevuelvePagina() throws Exception {
		PageQuery page = new PageQuery(1, 5);
		when(listUsers.execute(new ListUsersQuery(COMPANY_ID, "luis", "USER", "ACTIVE", page)))
				.thenReturn(PageResult.of(List.of(USER), page, 6));

		mockMvc.perform(get("/api/v1/users?page=1&size=5&q=luis&role=USER&status=ACTIVE").with(as("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(USER_ID.toString()))
				.andExpect(jsonPath("$.content[0].companyId").doesNotExist())
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.size").value(5))
				.andExpect(jsonPath("$.totalElements").value(6))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void list_conRolInvalidoEnElFiltro_responde400() throws Exception {
		mockMvc.perform(get("/api/v1/users?role=SUPER_ADMIN").with(as("ADMIN")))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(listUsers);
	}

	@Test
	void create_valido_responde201() throws Exception {
		when(createUser.execute(any())).thenReturn(USER);

		mockMvc.perform(post("/api/v1/users").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Luis","email":"luis@acme.com","role":"USER","initialPassword":"inicial123"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value("luis@acme.com"))
				.andExpect(jsonPath("$.mustChangePassword").value(true));
		verify(createUser).execute(new CreateUserCommand(COMPANY_ID, "Luis", "luis@acme.com", "USER", "inicial123"));
	}

	@Test
	void create_ignoraElCompanyIdDelBody() throws Exception {
		when(createUser.execute(any())).thenReturn(USER);

		mockMvc.perform(post("/api/v1/users").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Luis","email":"luis@acme.com","role":"USER","initialPassword":"inicial123",
						 "companyId":"%s"}
						""".formatted(UUID.randomUUID())))
				.andExpect(status().isCreated());

		ArgumentCaptor<CreateUserCommand> command = ArgumentCaptor.forClass(CreateUserCommand.class);
		verify(createUser).execute(command.capture());
		assertThat(command.getValue().companyId()).isEqualTo(COMPANY_ID);
	}

	@Test
	void create_conRolSuperAdmin_responde400EnRole() throws Exception {
		mockMvc.perform(post("/api/v1/users").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Luis","email":"luis@acme.com","role":"SUPER_ADMIN","initialPassword":"inicial123"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors.role").exists());
		verifyNoInteractions(createUser);
	}

	@Test
	void create_invalido_responde400ConLosCampos() throws Exception {
		mockMvc.perform(post("/api/v1/users").with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"","email":"no-es-email","initialPassword":"solotexto"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.role").exists())
				.andExpect(jsonPath("$.errors.initialPassword").exists());
	}

	@Test
	void get_deOtraEmpresa_responde404() throws Exception {
		when(getUserById.execute(new UserRef(COMPANY_ID, USER_ID))).thenThrow(new UserNotFoundException(USER_ID));

		mockMvc.perform(get("/api/v1/users/{id}", USER_ID).with(as("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
	}

	@Test
	void update_pasaElActorYLaEmpresa() throws Exception {
		when(updateUser.execute(any())).thenReturn(USER);

		mockMvc.perform(patch("/api/v1/users/{id}", USER_ID).with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\":\"MANAGER\"}"))
				.andExpect(status().isOk());
		verify(updateUser).execute(new UpdateUserCommand(COMPANY_ID, USER_ID, ADMIN_ID, null, "MANAGER"));
	}

	@Test
	void update_conNombreEnBlanco_responde400() throws Exception {
		mockMvc.perform(patch("/api/v1/users/{id}", USER_ID).with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"  \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists());
	}

	@Test
	void disable_aSiMismo_responde409() throws Exception {
		when(disableUser.execute(new DisableUserCommand(COMPANY_ID, ADMIN_ID, ADMIN_ID)))
				.thenThrow(new SelfModificationNotAllowedException());

		mockMvc.perform(post("/api/v1/users/{id}/disable", ADMIN_ID).with(as("ADMIN")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("USER_SELF_MODIFICATION"));
	}

	@Test
	void enable_responde200() throws Exception {
		when(enableUser.execute(new UserRef(COMPANY_ID, USER_ID))).thenReturn(USER);

		mockMvc.perform(post("/api/v1/users/{id}/enable", USER_ID).with(as("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void resetPassword_valido_responde204() throws Exception {
		mockMvc.perform(post("/api/v1/users/{id}/reset-password", USER_ID).with(as("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"newPassword\":\"nueva1234\"}"))
				.andExpect(status().isNoContent());
		verify(resetUserPassword).execute(new ResetUserPasswordCommand(COMPANY_ID, USER_ID, "nueva1234"));
	}

	@Test
	void resetPassword_debil_responde400() throws Exception {
		mockMvc.perform(post("/api/v1/users/{id}/reset-password", USER_ID).with(as("ADMIN"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"newPassword\":\"corta1\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.newPassword").exists());
		verifyNoInteractions(resetUserPassword);
	}

	@Test
	void managerOUser_responde403Forbidden() throws Exception {
		mockMvc.perform(get("/api/v1/users").with(as("MANAGER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		mockMvc.perform(get("/api/v1/users").with(as("USER")))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("FORBIDDEN"));
		verifyNoInteractions(listUsers);
	}

	@Test
	void superAdmin_responde403TenantRequired() throws Exception {
		mockMvc.perform(get("/api/v1/users").with(superAdmin()))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("TENANT_REQUIRED"));
		verifyNoInteractions(listUsers);
	}

	/** jwt() no pasa por el JwtAuthenticationConverter de la app: la autoridad ROLE_ se pone a mano. */
	private static JwtRequestPostProcessor as(String role) {
		return jwt().jwt(jwt -> jwt.subject(ADMIN_ID.toString()).claim("role", role)
				.claim("cid", COMPANY_ID.toString()))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private static JwtRequestPostProcessor superAdmin() {
		return jwt().jwt(jwt -> jwt.subject(UUID.randomUUID().toString()).claim("role", "SUPER_ADMIN"))
				.authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
	}
}

package xyz.orioportfolio.contaai.modules.auth.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import xyz.orioportfolio.contaai.modules.auth.application.command.ChangePasswordCommand;
import xyz.orioportfolio.contaai.modules.auth.application.command.LoginCommand;
import xyz.orioportfolio.contaai.modules.auth.application.command.LogoutCommand;
import xyz.orioportfolio.contaai.modules.auth.application.command.RefreshSessionCommand;
import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;
import xyz.orioportfolio.contaai.modules.auth.application.result.SessionUserResult;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.ChangePasswordUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.GetSessionUserUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.LoginUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.LogoutUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.RefreshSessionUseCase;
import xyz.orioportfolio.contaai.modules.auth.domain.exception.InvalidCredentialsException;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;

@WebMvcTest(AuthController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, RefreshCookieFactory.class, CurrentUserProvider.class })
class AuthControllerTest {

	private static final UUID USER_ID = UUID.randomUUID();
	private static final UUID COMPANY_ID = UUID.randomUUID();
	private static final SessionUserResult USER = new SessionUserResult(USER_ID, "Ana", "ana@acme.com", "ADMIN",
			COMPANY_ID, "Acme", true);
	private static final AuthResult SESSION = new AuthResult("jwt-de-prueba", 900, "refresh-de-prueba", USER);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private LoginUseCase loginUseCase;
	@MockitoBean
	private RefreshSessionUseCase refreshSessionUseCase;
	@MockitoBean
	private LogoutUseCase logoutUseCase;
	@MockitoBean
	private GetSessionUserUseCase getSessionUserUseCase;
	@MockitoBean
	private ChangePasswordUseCase changePasswordUseCase;

	@Test
	void login_valido_devuelveTokenYCookieHttpOnly() throws Exception {
		when(loginUseCase.execute(new LoginCommand("ana@acme.com", "secreta1"))).thenReturn(SESSION);

		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"ana@acme.com\",\"password\":\"secreta1\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").value("jwt-de-prueba"))
				.andExpect(jsonPath("$.expiresIn").value(900))
				.andExpect(jsonPath("$.user.id").value(USER_ID.toString()))
				.andExpect(jsonPath("$.user.companyName").value("Acme"))
				.andExpect(jsonPath("$.user.mustChangePassword").value(true))
				.andExpect(jsonPath("$.refreshToken").doesNotExist())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
						containsString("refresh_token=refresh-de-prueba"),
						containsString("HttpOnly"),
						containsString("SameSite=Lax"),
						containsString("Path=/api/v1/auth"),
						containsString("Max-Age=604800"))));
	}

	@Test
	void login_invalido_responde400() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"no-es-email\",\"password\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.password").exists());
		verifyNoInteractions(loginUseCase);
	}

	@Test
	void login_credencialesInvalidas_responde401() throws Exception {
		when(loginUseCase.execute(any())).thenThrow(new InvalidCredentialsException());

		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"ana@acme.com\",\"password\":\"otra\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Credenciales inválidas"));
	}

	@Test
	void login_ignoraUnAccessTokenVencidoEnElHeader() throws Exception {
		when(loginUseCase.execute(any())).thenReturn(SESSION);

		mockMvc.perform(post("/api/v1/auth/login").header(HttpHeaders.AUTHORIZATION, "Bearer token.invalido.x")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"ana@acme.com\",\"password\":\"secreta1\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void refresh_usaLaCookieYLaRota() throws Exception {
		when(refreshSessionUseCase.execute(new RefreshSessionCommand("valor-cookie"))).thenReturn(SESSION);

		mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", "valor-cookie")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").value("jwt-de-prueba"))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=refresh-de-prueba")));
	}

	@Test
	void logout_responde204YBorraLaCookie() throws Exception {
		mockMvc.perform(post("/api/v1/auth/logout").cookie(new Cookie("refresh_token", "valor-cookie")))
				.andExpect(status().isNoContent())
				.andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
						containsString("refresh_token="),
						containsString("Max-Age=0"),
						containsString("Path=/api/v1/auth"))));
		verify(logoutUseCase).execute(new LogoutCommand("valor-cookie"));
	}

	@Test
	void logout_sinCookie_igualResponde204() throws Exception {
		mockMvc.perform(post("/api/v1/auth/logout"))
				.andExpect(status().isNoContent());
		verify(logoutUseCase).execute(new LogoutCommand(null));
	}

	@Test
	void me_sinToken_responde401ProblemDetail() throws Exception {
		mockMvc.perform(get("/api/v1/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
	}

	@Test
	void me_conToken_devuelveElUsuario() throws Exception {
		when(getSessionUserUseCase.execute(USER_ID)).thenReturn(USER);

		mockMvc.perform(get("/api/v1/auth/me").with(token(false)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("ana@acme.com"))
				.andExpect(jsonPath("$.role").value("ADMIN"))
				.andExpect(jsonPath("$.companyId").value(COMPANY_ID.toString()));
	}

	@Test
	void me_conPwd_estaPermitido() throws Exception {
		when(getSessionUserUseCase.execute(USER_ID)).thenReturn(USER);

		mockMvc.perform(get("/api/v1/auth/me").with(token(true)))
				.andExpect(status().isOk());
	}

	@Test
	void rutaProtegida_conPwd_responde403PasswordChangeRequired() throws Exception {
		mockMvc.perform(get("/api/v1/companies").with(token(true)))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
	}

	@Test
	void changePassword_valido_responde204ConUsuarioYCookie() throws Exception {
		mockMvc.perform(post("/api/v1/auth/change-password").with(token(true))
				.cookie(new Cookie("refresh_token", "valor-cookie"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"currentPassword\":\"vieja123\",\"newPassword\":\"nueva1234\"}"))
				.andExpect(status().isNoContent());

		ArgumentCaptor<ChangePasswordCommand> command = ArgumentCaptor.forClass(ChangePasswordCommand.class);
		verify(changePasswordUseCase).execute(command.capture());
		assertThat(command.getValue())
				.isEqualTo(new ChangePasswordCommand(USER_ID, "vieja123", "nueva1234", "valor-cookie"));
	}

	@Test
	void changePassword_nuevaDebil_responde400() throws Exception {
		mockMvc.perform(post("/api/v1/auth/change-password").with(token(false))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"currentPassword\":\"vieja123\",\"newPassword\":\"solotexto\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors.newPassword").value("debe contener al menos una letra y un número"));
		verifyNoInteractions(changePasswordUseCase);
	}

	@Test
	void changePassword_sinToken_responde401() throws Exception {
		mockMvc.perform(post("/api/v1/auth/change-password").contentType(MediaType.APPLICATION_JSON)
				.content("{\"currentPassword\":\"vieja123\",\"newPassword\":\"nueva1234\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	private static JwtRequestPostProcessor token(boolean mustChangePassword) {
		return jwt().jwt(jwt -> {
			jwt.subject(USER_ID.toString()).claim("role", "ADMIN").claim("cid", COMPANY_ID.toString());
			if (mustChangePassword) {
				jwt.claim("pwd", true);
			}
		});
	}
}

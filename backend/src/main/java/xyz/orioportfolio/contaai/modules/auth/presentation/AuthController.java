package xyz.orioportfolio.contaai.modules.auth.presentation;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import xyz.orioportfolio.contaai.modules.auth.application.command.LogoutCommand;
import xyz.orioportfolio.contaai.modules.auth.application.command.RefreshSessionCommand;
import xyz.orioportfolio.contaai.modules.auth.application.result.AuthResult;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.ChangePasswordUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.GetSessionUserUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.LoginUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.LogoutUseCase;
import xyz.orioportfolio.contaai.modules.auth.application.usecase.RefreshSessionUseCase;
import xyz.orioportfolio.contaai.modules.auth.presentation.dto.AuthResponse;
import xyz.orioportfolio.contaai.modules.auth.presentation.dto.ChangePasswordRequest;
import xyz.orioportfolio.contaai.modules.auth.presentation.dto.LoginRequest;
import xyz.orioportfolio.contaai.modules.auth.presentation.dto.SessionUserResponse;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;

/** Acciones de sesión. Es la única excepción a la regla del recurso en plural. */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio y cierre de sesión, renovación y cambio de contraseña")
public class AuthController {

	private final LoginUseCase loginUseCase;
	private final RefreshSessionUseCase refreshSessionUseCase;
	private final LogoutUseCase logoutUseCase;
	private final GetSessionUserUseCase getSessionUserUseCase;
	private final ChangePasswordUseCase changePasswordUseCase;
	private final RefreshCookieFactory cookieFactory;
	private final CurrentUserProvider currentUserProvider;

	public AuthController(LoginUseCase loginUseCase, RefreshSessionUseCase refreshSessionUseCase,
			LogoutUseCase logoutUseCase, GetSessionUserUseCase getSessionUserUseCase,
			ChangePasswordUseCase changePasswordUseCase, RefreshCookieFactory cookieFactory,
			CurrentUserProvider currentUserProvider) {
		this.loginUseCase = loginUseCase;
		this.refreshSessionUseCase = refreshSessionUseCase;
		this.logoutUseCase = logoutUseCase;
		this.getSessionUserUseCase = getSessionUserUseCase;
		this.changePasswordUseCase = changePasswordUseCase;
		this.cookieFactory = cookieFactory;
		this.currentUserProvider = currentUserProvider;
	}

	@PostMapping("/login")
	@Operation(summary = "Iniciar sesión con email y contraseña; deja el refresh token en una cookie HttpOnly")
	public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		return withSession(loginUseCase.execute(request.toCommand()));
	}

	@PostMapping("/refresh")
	@Operation(summary = "Renovar la sesión con la cookie refresh_token; la rota")
	public ResponseEntity<AuthResponse> refresh(
			@CookieValue(name = RefreshCookieFactory.COOKIE_NAME, required = false) String refreshToken) {
		return withSession(refreshSessionUseCase.execute(new RefreshSessionCommand(refreshToken)));
	}

	@PostMapping("/logout")
	@Operation(summary = "Cerrar la sesión: revoca el refresh token y borra la cookie")
	public ResponseEntity<Void> logout(
			@CookieValue(name = RefreshCookieFactory.COOKIE_NAME, required = false) String refreshToken) {
		logoutUseCase.execute(new LogoutCommand(refreshToken));
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, cookieFactory.clear().toString())
				.build();
	}

	@GetMapping("/me")
	@Operation(summary = "Usuario de la sesión actual")
	public SessionUserResponse me() {
		return SessionUserResponse.from(getSessionUserUseCase.execute(currentUserProvider.get().userId()));
	}

	@PostMapping("/change-password")
	@Operation(summary = "Cambiar la propia contraseña; cierra las demás sesiones del usuario")
	public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
			@CookieValue(name = RefreshCookieFactory.COOKIE_NAME, required = false) String refreshToken) {
		changePasswordUseCase.execute(request.toCommand(currentUserProvider.get().userId(), refreshToken));
		return ResponseEntity.noContent().build();
	}

	private ResponseEntity<AuthResponse> withSession(AuthResult result) {
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, cookieFactory.create(result.refreshToken()).toString())
				.body(AuthResponse.from(result));
	}
}

package xyz.orioportfolio.contaai.shared.security;

import java.io.IOException;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import xyz.orioportfolio.contaai.shared.exception.ForbiddenException;

/**
 * Si el JWT trae {@code pwd = true} (el usuario debe cambiar la contraseña), bloquea toda la API
 * con 403 {@code PASSWORD_CHANGE_REQUIRED}, salvo las rutas necesarias para cambiarla.
 * No es un @Component: lo registra SecurityConfig dentro de la cadena de Spring Security.
 */
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {

	static final Set<String> ALLOWED_PATHS = Set.of(
			"/api/v1/auth/me",
			"/api/v1/auth/change-password",
			"/api/v1/auth/logout",
			"/api/v1/auth/refresh");

	private final HandlerExceptionResolver exceptionResolver;

	public PasswordChangeRequiredFilter(HandlerExceptionResolver exceptionResolver) {
		this.exceptionResolver = exceptionResolver;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		if (mustChangePassword() && isBlocked(pathOf(request))) {
			exceptionResolver.resolveException(request, response, null, new ForbiddenException(
					"PASSWORD_CHANGE_REQUIRED", "Debe cambiar la contraseña antes de continuar."));
			return;
		}
		chain.doFilter(request, response);
	}

	private static boolean mustChangePassword() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication instanceof JwtAuthenticationToken token
				&& Boolean.TRUE.equals(token.getToken().getClaimAsBoolean(CurrentUserProvider.CLAIM_MUST_CHANGE_PASSWORD));
	}

	private static boolean isBlocked(String path) {
		return path.startsWith("/api/") && !ALLOWED_PATHS.contains(path);
	}

	private static String pathOf(HttpServletRequest request) {
		return request.getRequestURI().substring(request.getContextPath().length());
	}
}

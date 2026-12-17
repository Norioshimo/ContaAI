package xyz.orioportfolio.contaai.shared.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.servlet.HandlerExceptionResolver;

import xyz.orioportfolio.contaai.shared.exception.UnauthorizedException;

/**
 * Petición sin token o con un JWT inválido: 401 {@code UNAUTHORIZED}. Delega en el
 * GlobalExceptionHandler para que el cuerpo sea el mismo ProblemDetail que el resto de la API.
 */
public class ProblemDetailAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final HandlerExceptionResolver exceptionResolver;

	public ProblemDetailAuthenticationEntryPoint(HandlerExceptionResolver exceptionResolver) {
		this.exceptionResolver = exceptionResolver;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) {
		response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
		exceptionResolver.resolveException(request, response, null,
				new UnauthorizedException("UNAUTHORIZED", "Se requiere autenticación."));
	}
}

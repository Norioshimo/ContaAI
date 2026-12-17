package xyz.orioportfolio.contaai.shared.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

import xyz.orioportfolio.contaai.shared.exception.ForbiddenException;

/** Usuario autenticado sin permiso para la ruta: 403 {@code FORBIDDEN} como ProblemDetail. */
public class ProblemDetailAccessDeniedHandler implements AccessDeniedHandler {

	private final HandlerExceptionResolver exceptionResolver;

	public ProblemDetailAccessDeniedHandler(HandlerExceptionResolver exceptionResolver) {
		this.exceptionResolver = exceptionResolver;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) {
		exceptionResolver.resolveException(request, response, null,
				new ForbiddenException("FORBIDDEN", "No tiene permiso para realizar esta acción."));
	}
}

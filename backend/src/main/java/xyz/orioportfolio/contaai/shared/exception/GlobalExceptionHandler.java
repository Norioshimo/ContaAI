package xyz.orioportfolio.contaai.shared.exception;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Convierte toda excepción en un ProblemDetail (RFC 9457) con la propiedad {@code code} estable.
 * Extiende ResponseEntityExceptionHandler para que los errores propios de Spring MVC
 * (ruta inexistente, método no permitido, JSON ilegible...) salgan con el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	static final String CODE = "code";
	static final String ERRORS = "errors";
	static final String VALIDATION_ERROR = "VALIDATION_ERROR";
	static final String INTERNAL_ERROR = "INTERNAL_ERROR";
	static final String FORBIDDEN = "FORBIDDEN";

	@ExceptionHandler(DomainException.class)
	public ProblemDetail handleDomain(DomainException ex, HttpServletRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(statusOf(ex), ex.getMessage());
		problem.setInstance(URI.create(request.getRequestURI()));
		problem.setProperty(CODE, ex.getCode());
		return problem;
	}

	/** Rechazo de {@code @PreAuthorize}: se lanza dentro del controller, no en el filtro de seguridad. */
	@ExceptionHandler(AccessDeniedException.class)
	public ProblemDetail handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		return handleDomain(new ForbiddenException(FORBIDDEN, "No tiene permiso para realizar esta acción."), request);
	}

	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Error no controlado", ex);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
				HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado.");
		problem.setInstance(URI.create(request.getRequestURI()));
		problem.setProperty(CODE, INTERNAL_ERROR);
		return problem;
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));

		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "La solicitud tiene campos inválidos.");
		problem.setProperty(CODE, VALIDATION_ERROR);
		problem.setProperty(ERRORS, errors);
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	/** Punto común de los errores de Spring MVC: completa {@code instance} y {@code code} si faltan. */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
		if (response != null && response.getBody() instanceof ProblemDetail problem) {
			if (problem.getInstance() == null && request instanceof ServletWebRequest servletRequest) {
				problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
			}
			if (problem.getProperties() == null || !problem.getProperties().containsKey(CODE)) {
				problem.setProperty(CODE, codeOf(statusCode));
			}
		}
		return response;
	}

	private static HttpStatus statusOf(DomainException ex) {
		if (ex instanceof NotFoundException) {
			return HttpStatus.NOT_FOUND;
		}
		if (ex instanceof ConflictException) {
			return HttpStatus.CONFLICT;
		}
		if (ex instanceof ForbiddenException) {
			return HttpStatus.FORBIDDEN;
		}
		if (ex instanceof UnauthorizedException) {
			return HttpStatus.UNAUTHORIZED;
		}
		if (ex instanceof ServiceUnavailableException) {
			return HttpStatus.SERVICE_UNAVAILABLE;
		}
		return HttpStatus.UNPROCESSABLE_CONTENT;
	}

	private static String codeOf(HttpStatusCode statusCode) {
		HttpStatus status = HttpStatus.resolve(statusCode.value());
		return status != null ? status.name() : "HTTP_" + statusCode.value();
	}
}

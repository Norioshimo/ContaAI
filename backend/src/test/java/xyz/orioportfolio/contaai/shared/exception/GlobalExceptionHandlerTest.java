package xyz.orioportfolio.contaai.shared.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new FailingController())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void notFound_responde404ConCode() throws Exception {
		mockMvc.perform(get("/test/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("COMPANY_NOT_FOUND"))
				.andExpect(jsonPath("$.detail").value("No existe la empresa."))
				.andExpect(jsonPath("$.instance").value("/test/not-found"));
	}

	@Test
	void conflict_responde409() throws Exception {
		mockMvc.perform(get("/test/conflict"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("COMPANY_ALREADY_EXISTS"));
	}

	@Test
	void forbidden_responde403() throws Exception {
		mockMvc.perform(get("/test/forbidden"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("COMPANY_ACCESS_DENIED"));
	}

	@Test
	void unauthorized_responde401() throws Exception {
		mockMvc.perform(get("/test/unauthorized"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.detail").value("Credenciales inválidas"));
	}

	@Test
	void serviceUnavailable_responde503() throws Exception {
		mockMvc.perform(get("/test/unavailable"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("ASSISTANT_UNAVAILABLE"));
	}

	@Test
	void domainExceptionDirecta_responde422() throws Exception {
		mockMvc.perform(get("/test/domain"))
				.andExpect(status().isUnprocessableContent())
				.andExpect(jsonPath("$.code").value("INVALID_RUC"));
	}

	@Test
	void validacion_responde400ConErrores() throws Exception {
		mockMvc.perform(post("/test/validation").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors.email").exists());
	}

	@Test
	void errorInesperado_responde500SinStacktrace() throws Exception {
		mockMvc.perform(get("/test/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.detail").value("Ocurrió un error inesperado."))
				.andExpect(jsonPath("$.trace").doesNotExist());
	}

	@RestController
	static class FailingController {

		record EmailRequest(@NotBlank String email) {
		}

		@GetMapping("/test/not-found")
		void notFound() {
			throw new NotFoundException("COMPANY_NOT_FOUND", "No existe la empresa.");
		}

		@GetMapping("/test/conflict")
		void conflict() {
			throw new ConflictException("COMPANY_ALREADY_EXISTS", "La empresa ya existe.");
		}

		@GetMapping("/test/forbidden")
		void forbidden() {
			throw new ForbiddenException("COMPANY_ACCESS_DENIED", "Sin acceso a la empresa.");
		}

		@GetMapping("/test/unauthorized")
		void unauthorized() {
			throw new UnauthorizedException("INVALID_CREDENTIALS", "Credenciales inválidas");
		}

		@GetMapping("/test/unavailable")
		void unavailable() {
			throw new ServiceUnavailableException("ASSISTANT_UNAVAILABLE", "No disponible.", new RuntimeException());
		}

		@GetMapping("/test/domain")
		void domain() {
			throw new DomainException("INVALID_RUC", "El RUC no es válido.");
		}

		@PostMapping("/test/validation")
		void validation(@Valid @RequestBody EmailRequest request) {
		}

		@GetMapping("/test/boom")
		void boom() {
			throw new IllegalStateException("detalle interno que no debe salir");
		}
	}
}

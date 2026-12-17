package xyz.orioportfolio.contaai.modules.chat.presentation;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import xyz.orioportfolio.contaai.modules.chat.application.command.AskQuestionCommand;
import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.SourceResult;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.AskQuestionUseCase;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.AssistantUnavailableException;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;
import xyz.orioportfolio.contaai.shared.security.TenantContext;

@WebMvcTest(QuestionController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, CurrentUserProvider.class, TenantContext.class })
class QuestionControllerTest {

	private static final UUID COMPANY_ID = UUID.randomUUID();

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AskQuestionUseCase askQuestion;

	@ParameterizedTest
	@ValueSource(strings = { "ADMIN", "MANAGER", "USER" })
	void respondeConFuentes(String role) throws Exception {
		SourceResult source = new SourceResult(1, UUID.randomUUID(), UUID.randomUUID(), "iva.pdf", 2, 0.9, "texto");
		when(askQuestion.execute(new AskQuestionCommand(COMPANY_ID, "¿IVA?")))
				.thenReturn(new AnswerResult("El 12 [1].", true, List.of(source)));

		ask(role, COMPANY_ID, "{\"question\":\"¿IVA?\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.answer").value("El 12 [1]."))
				.andExpect(jsonPath("$.grounded").value(true))
				.andExpect(jsonPath("$.sources[0].ref").value(1))
				.andExpect(jsonPath("$.sources[0].documentId").value(source.documentId().toString()))
				.andExpect(jsonPath("$.sources[0].filename").value("iva.pdf"))
				.andExpect(jsonPath("$.sources[0].pageNumber").value(2))
				.andExpect(jsonPath("$.sources[0].excerpt").value("texto"));

		verify(askQuestion).execute(new AskQuestionCommand(COMPANY_ID, "¿IVA?"));
	}

	@Test
	void preguntaVaciaOMuyLarga_responde400() throws Exception {
		for (String question : List.of("", "   ", "a".repeat(2001))) {
			ask("USER", COMPANY_ID, "{\"question\":\"" + question + "\"}")
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
					.andExpect(jsonPath("$.errors.question").exists());
		}
		verifyNoInteractions(askQuestion);
	}

	@Test
	void fallaDelModelo_responde503() throws Exception {
		when(askQuestion.execute(new AskQuestionCommand(COMPANY_ID, "x")))
				.thenThrow(new AssistantUnavailableException(new RuntimeException("timeout")));

		ask("USER", COMPANY_ID, "{\"question\":\"x\"}")
				.andExpect(status().isServiceUnavailable())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("ASSISTANT_UNAVAILABLE"))
				.andExpect(jsonPath("$.detail")
						.value("El asistente no está disponible en este momento. Intentá de nuevo."));
	}

	@Test
	void superAdmin_responde403TenantRequired() throws Exception {
		ask("SUPER_ADMIN", null, "{\"question\":\"x\"}")
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("TENANT_REQUIRED"));
		verifyNoInteractions(askQuestion);
	}

	private ResultActions ask(String role, UUID companyId, String body) throws Exception {
		return mockMvc.perform(post("/api/v1/questions")
				.with(jwt().jwt(token -> {
					token.subject(UUID.randomUUID().toString()).claim("role", role);
					if (companyId != null) {
						token.claim("cid", companyId.toString());
					}
				}).authorities(new SimpleGrantedAuthority("ROLE_" + role)))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}
}

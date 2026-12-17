package xyz.orioportfolio.contaai.modules.chat.presentation;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import xyz.orioportfolio.contaai.modules.chat.application.command.DeleteConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.SendMessageCommand;
import xyz.orioportfolio.contaai.modules.chat.application.command.StartConversationCommand;
import xyz.orioportfolio.contaai.modules.chat.application.query.GetConversationQuery;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.MessageResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.MessageSourceResult;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.DeleteConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.GetConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.ListConversationsUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.RenameConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.SendMessageUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.StartConversationUseCase;
import xyz.orioportfolio.contaai.modules.chat.domain.exception.ConversationNotFoundException;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;
import xyz.orioportfolio.contaai.shared.security.TenantContext;

@WebMvcTest(ConversationController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, CurrentUserProvider.class, TenantContext.class })
class ConversationControllerTest {

	private static final UUID COMPANY = UUID.randomUUID();
	private static final UUID USER = UUID.randomUUID();
	private static final UUID ID = UUID.randomUUID();
	private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private StartConversationUseCase startConversation;
	@MockitoBean
	private ListConversationsUseCase listConversations;
	@MockitoBean
	private GetConversationUseCase getConversation;
	@MockitoBean
	private RenameConversationUseCase renameConversation;
	@MockitoBean
	private DeleteConversationUseCase deleteConversation;
	@MockitoBean
	private SendMessageUseCase sendMessage;

	@Test
	void crear_responde201ConElUsuarioDelJwt() throws Exception {
		when(startConversation.execute(new StartConversationCommand(COMPANY, USER)))
				.thenReturn(new ConversationResult(ID, null, NOW, NOW));

		as(post("/api/v1/conversations"), "{}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(ID.toString()))
				.andExpect(jsonPath("$.title").isEmpty());
	}

	@Test
	void enviarPregunta_responde201ConFuentes() throws Exception {
		var source = new MessageSourceResult(1, null, "iva.pdf", 2, 0.9, "texto");
		when(sendMessage.execute(new SendMessageCommand(COMPANY, USER, ID, "¿IVA?"))).thenReturn(
				new MessageResult(UUID.randomUUID(), "ASSISTANT", "El 12 [1].", true, NOW, List.of(source)));

		as(post("/api/v1/conversations/{id}/messages", ID), "{\"question\":\"¿IVA?\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.role").value("ASSISTANT"))
				.andExpect(jsonPath("$.sources[0].filename").value("iva.pdf"))
				.andExpect(jsonPath("$.sources[0].relevanceScore").value(0.9));
	}

	@Test
	void eliminar_responde204() throws Exception {
		as(delete("/api/v1/conversations/{id}", ID), "")
				.andExpect(status().isNoContent());

		verify(deleteConversation).execute(new DeleteConversationCommand(COMPANY, USER, ID));
	}

	@Test
	void requestInvalido_responde400() throws Exception {
		for (String question : List.of("", "   ", "a".repeat(2001))) {
			as(post("/api/v1/conversations/{id}/messages", ID), "{\"question\":\"" + question + "\"}")
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		}
		for (String title : List.of("", "   ", "a".repeat(121))) {
			as(patch("/api/v1/conversations/{id}", ID), "{\"title\":\"" + title + "\"}")
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		}
		as(post("/api/v1/conversations/{id}/messages", ID), "{\"question\":\"¿IVA?\",\"model\":\"gemini-x\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(sendMessage, renameConversation);
	}

	@Test
	void conversacionAjena_responde404() throws Exception {
		when(getConversation.execute(new GetConversationQuery(COMPANY, USER, ID)))
				.thenThrow(new ConversationNotFoundException(ID));

		as(get("/api/v1/conversations/{id}", ID), "")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CONVERSATION_NOT_FOUND"));
	}

	private ResultActions as(MockHttpServletRequestBuilder request, String body) throws Exception {
		return mockMvc.perform(request
				.with(jwt().jwt(token -> token.subject(USER.toString()).claim("role", "USER")
						.claim("cid", COMPANY.toString()))
						.authorities(new SimpleGrantedAuthority("ROLE_USER")))
				.contentType(MediaType.APPLICATION_JSON)
				.content(body));
	}
}

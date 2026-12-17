package xyz.orioportfolio.contaai.modules.dashboard.presentation;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationStats;
import xyz.orioportfolio.contaai.modules.dashboard.application.query.GetDashboardQuery;
import xyz.orioportfolio.contaai.modules.dashboard.application.result.DashboardResult;
import xyz.orioportfolio.contaai.modules.dashboard.application.usecase.GetDashboardUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentStats;
import xyz.orioportfolio.contaai.shared.security.CurrentUserProvider;
import xyz.orioportfolio.contaai.shared.security.SecurityConfig;
import xyz.orioportfolio.contaai.shared.security.TenantContext;

@WebMvcTest(DashboardController.class)
@ActiveProfiles("test")
@Import({ SecurityConfig.class, CurrentUserProvider.class, TenantContext.class })
class DashboardControllerTest {

	private static final UUID COMPANY = UUID.randomUUID();
	private static final UUID USER = UUID.randomUUID();
	private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private GetDashboardUseCase getDashboard;

	@Test
	void miembro_recibeLasMetricasDeSuEmpresa() throws Exception {
		var document = new DocumentResult(UUID.randomUUID(), "iva.pdf", "PDF", 10, "FAILED", null, "x", 3, USER, "Ana",
				NOW, null);
		var conversation = new ConversationResult(UUID.randomUUID(), null, NOW, NOW);
		when(getDashboard.execute(new GetDashboardQuery(COMPANY, USER))).thenReturn(new DashboardResult(
				new DocumentStats(4, 1, 2, 1), new ConversationStats(5, 1), List.of(document), List.of(conversation)));

		mockMvc.perform(get("/api/v1/stats").with(jwt()
				.jwt(token -> token.subject(USER.toString()).claim("role", "USER").claim("cid", COMPANY.toString()))
				.authorities(new SimpleGrantedAuthority("ROLE_USER"))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.documents.total").value(4))
				.andExpect(jsonPath("$.documents.inProgress").value(2))
				.andExpect(jsonPath("$.conversations.companyTotal").value(5))
				.andExpect(jsonPath("$.conversations.mine").value(1))
				.andExpect(jsonPath("$.recentDocuments[0].status").value("FAILED"))
				.andExpect(jsonPath("$.recentConversations[0].title").isEmpty());
	}

	@Test
	void superAdmin_recibe403TenantRequired() throws Exception {
		mockMvc.perform(get("/api/v1/stats").with(jwt()
				.jwt(token -> token.subject(USER.toString()).claim("role", "SUPER_ADMIN"))
				.authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code").value("TENANT_REQUIRED"));
		verifyNoInteractions(getDashboard);
	}
}

package xyz.orioportfolio.contaai.modules.dashboard.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.chat.application.query.ListConversationsQuery;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationStats;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.GetConversationStatsUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.ListConversationsUseCase;
import xyz.orioportfolio.contaai.modules.dashboard.application.query.GetDashboardQuery;
import xyz.orioportfolio.contaai.modules.dashboard.application.result.DashboardResult;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentsQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentStats;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.GetDocumentStatsUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ListDocumentsUseCase;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

class GetDashboardUseCaseTest {

	private final GetDocumentStatsUseCase documentStats = mock(GetDocumentStatsUseCase.class);
	private final GetConversationStatsUseCase conversationStats = mock(GetConversationStatsUseCase.class);
	private final ListDocumentsUseCase listDocuments = mock(ListDocumentsUseCase.class);
	private final ListConversationsUseCase listConversations = mock(ListConversationsUseCase.class);
	private final GetDashboardUseCase useCase = new GetDashboardUseCase(documentStats, conversationStats,
			listDocuments, listConversations);

	@Test
	void componeLasCifrasYLosUltimosCinco() {
		UUID company = UUID.randomUUID();
		UUID user = UUID.randomUUID();
		PageQuery recent = new PageQuery(0, 5);
		var document = new DocumentResult(UUID.randomUUID(), "iva.pdf", "PDF", 10, "COMPLETED", 1, null, 1, user,
				"Ana", Instant.EPOCH, Instant.EPOCH);
		var conversation = new ConversationResult(UUID.randomUUID(), "IVA", Instant.EPOCH, Instant.EPOCH);
		when(documentStats.execute(company)).thenReturn(new DocumentStats(1, 1, 0, 0));
		when(conversationStats.execute(company, user)).thenReturn(new ConversationStats(3, 1));
		when(listDocuments.execute(new ListDocumentsQuery(company, null, null, recent)))
				.thenReturn(PageResult.of(List.of(document), recent, 1));
		when(listConversations.execute(new ListConversationsQuery(company, user, recent)))
				.thenReturn(PageResult.of(List.of(conversation), recent, 1));

		DashboardResult result = useCase.execute(new GetDashboardQuery(company, user));

		assertThat(result).isEqualTo(new DashboardResult(new DocumentStats(1, 1, 0, 0), new ConversationStats(3, 1),
				List.of(document), List.of(conversation)));
	}
}

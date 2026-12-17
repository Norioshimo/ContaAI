package xyz.orioportfolio.contaai.modules.dashboard.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.chat.application.query.ListConversationsQuery;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.GetConversationStatsUseCase;
import xyz.orioportfolio.contaai.modules.chat.application.usecase.ListConversationsUseCase;
import xyz.orioportfolio.contaai.modules.dashboard.application.query.GetDashboardQuery;
import xyz.orioportfolio.contaai.modules.dashboard.application.result.DashboardResult;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentsQuery;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.GetDocumentStatsUseCase;
import xyz.orioportfolio.contaai.modules.documents.application.usecase.ListDocumentsUseCase;
import xyz.orioportfolio.contaai.shared.util.PageQuery;

/**
 * Resumen de la empresa: cifras y actividad reciente. Los documentos son los de la empresa; las
 * conversaciones recientes, solo las del usuario.
 */
@Service
public class GetDashboardUseCase {

	private static final PageQuery RECENT = new PageQuery(0, 5);

	private final GetDocumentStatsUseCase getDocumentStats;
	private final GetConversationStatsUseCase getConversationStats;
	private final ListDocumentsUseCase listDocuments;
	private final ListConversationsUseCase listConversations;

	public GetDashboardUseCase(GetDocumentStatsUseCase getDocumentStats,
			GetConversationStatsUseCase getConversationStats, ListDocumentsUseCase listDocuments,
			ListConversationsUseCase listConversations) {
		this.getDocumentStats = getDocumentStats;
		this.getConversationStats = getConversationStats;
		this.listDocuments = listDocuments;
		this.listConversations = listConversations;
	}

	@Transactional(readOnly = true)
	public DashboardResult execute(GetDashboardQuery query) {
		return new DashboardResult(getDocumentStats.execute(query.companyId()),
				getConversationStats.execute(query.companyId(), query.userId()),
				listDocuments.execute(new ListDocumentsQuery(query.companyId(), null, null, RECENT)).content(),
				listConversations.execute(new ListConversationsQuery(query.companyId(), query.userId(), RECENT))
						.content());
	}
}

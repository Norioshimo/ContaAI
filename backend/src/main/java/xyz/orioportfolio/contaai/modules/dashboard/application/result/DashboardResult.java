package xyz.orioportfolio.contaai.modules.dashboard.application.result;

import java.util.List;

import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.ConversationStats;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentStats;

public record DashboardResult(DocumentStats documents, ConversationStats conversations,
		List<DocumentResult> recentDocuments, List<ConversationResult> recentConversations) {
}

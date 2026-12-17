package xyz.orioportfolio.contaai.modules.dashboard.presentation.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.dashboard.application.result.DashboardResult;

public record DashboardResponse(Documents documents, Conversations conversations,
		List<RecentDocument> recentDocuments, List<RecentConversation> recentConversations) {

	/** {@code inProgress} = PENDING + PROCESSING. */
	public record Documents(long total, long completed, long inProgress, long failed) {
	}

	public record Conversations(long companyTotal, long mine) {
	}

	public record RecentDocument(UUID id, String filename, String status, Instant createdAt) {
	}

	public record RecentConversation(UUID id, String title, Instant updatedAt) {
	}

	public static DashboardResponse from(DashboardResult result) {
		var documents = result.documents();
		var conversations = result.conversations();
		return new DashboardResponse(
				new Documents(documents.total(), documents.completed(), documents.inProgress(), documents.failed()),
				new Conversations(conversations.companyTotal(), conversations.mine()),
				result.recentDocuments().stream()
						.map(d -> new RecentDocument(d.id(), d.filename(), d.status(), d.createdAt()))
						.toList(),
				result.recentConversations().stream()
						.map(c -> new RecentConversation(c.id(), c.title(), c.updatedAt()))
						.toList());
	}
}

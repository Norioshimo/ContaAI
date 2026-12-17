package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.application.result.MessageResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.MessageSourceResult;

public record MessageResponse(UUID id, String role, String content, Boolean grounded, Instant createdAt,
		List<Source> sources) {

	public record Source(int ref, UUID documentId, String filename, Integer pageNumber, double relevanceScore,
			String excerpt) {

		static Source from(MessageSourceResult source) {
			return new Source(source.ref(), source.documentId(), source.filename(), source.pageNumber(),
					source.relevanceScore(), source.excerpt());
		}
	}

	public static MessageResponse from(MessageResult result) {
		return new MessageResponse(result.id(), result.role(), result.content(), result.grounded(), result.createdAt(),
				result.sources().stream().map(Source::from).toList());
	}
}

package xyz.orioportfolio.contaai.modules.chat.application.result;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.MessageSource;

public record MessageSourceResult(int ref, UUID documentId, String filename, Integer pageNumber, double relevanceScore,
		String excerpt) {

	public static MessageSourceResult from(MessageSource source) {
		return new MessageSourceResult(source.ref(), source.documentId(), source.filename(), source.pageNumber(),
				source.relevanceScore(), source.excerpt());
	}
}

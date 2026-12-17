package xyz.orioportfolio.contaai.modules.chat.application.result;

import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.domain.model.Citation;

public record SourceResult(int ref, UUID chunkId, UUID documentId, String filename, Integer pageNumber, double score,
		String excerpt) {

	public static SourceResult from(Citation citation) {
		var fragment = citation.fragment();
		return new SourceResult(citation.ref(), fragment.chunkId(), fragment.documentId(), fragment.filename(),
				fragment.pageNumber(), fragment.score(), citation.excerpt());
	}
}

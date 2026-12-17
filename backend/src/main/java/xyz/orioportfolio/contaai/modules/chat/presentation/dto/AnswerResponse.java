package xyz.orioportfolio.contaai.modules.chat.presentation.dto;

import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.chat.application.result.AnswerResult;
import xyz.orioportfolio.contaai.modules.chat.application.result.SourceResult;

public record AnswerResponse(String answer, boolean grounded, List<Source> sources) {

	public record Source(int ref, UUID chunkId, UUID documentId, String filename, Integer pageNumber, double score,
			String excerpt) {

		static Source from(SourceResult source) {
			return new Source(source.ref(), source.chunkId(), source.documentId(), source.filename(),
					source.pageNumber(), source.score(), source.excerpt());
		}
	}

	public static AnswerResponse from(AnswerResult result) {
		return new AnswerResponse(result.answer(), result.grounded(),
				result.sources().stream().map(Source::from).toList());
	}
}

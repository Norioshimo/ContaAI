package xyz.orioportfolio.contaai.modules.chat.application.result;

import java.util.List;

import xyz.orioportfolio.contaai.modules.chat.domain.model.GroundedAnswer;

public record AnswerResult(String answer, boolean grounded, List<SourceResult> sources) {

	public static AnswerResult from(GroundedAnswer answer) {
		return new AnswerResult(answer.text(), answer.grounded(),
				answer.citations().stream().map(SourceResult::from).toList());
	}
}

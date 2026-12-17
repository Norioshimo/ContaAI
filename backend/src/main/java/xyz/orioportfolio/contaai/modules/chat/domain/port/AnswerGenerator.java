package xyz.orioportfolio.contaai.modules.chat.domain.port;

import java.util.List;

import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;
import xyz.orioportfolio.contaai.modules.chat.domain.model.ContextFragment;

/** Modelo de lenguaje que redacta la respuesta a partir del contexto numerado desde 1. */
public interface AnswerGenerator {

	/** Texto crudo del modelo. {@code model} nulo usa el predeterminado. */
	String generate(String question, List<ContextFragment> context, AnswerModel model);
}

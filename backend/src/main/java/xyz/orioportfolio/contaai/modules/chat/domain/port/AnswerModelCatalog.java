package xyz.orioportfolio.contaai.modules.chat.domain.port;

import java.util.List;

import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModelOption;

/** Modelos que se pueden elegir al preguntar. */
public interface AnswerModelCatalog {

	List<AnswerModelOption> options();
}

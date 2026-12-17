package xyz.orioportfolio.contaai.modules.chat.application.usecase;

import java.util.List;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModelOption;
import xyz.orioportfolio.contaai.modules.chat.domain.port.AnswerModelCatalog;

/** Modelos que se pueden elegir al preguntar. */
@Service
public class ListAnswerModelsUseCase {

	private final AnswerModelCatalog catalog;

	public ListAnswerModelsUseCase(AnswerModelCatalog catalog) {
		this.catalog = catalog;
	}

	public List<AnswerModelOption> execute() {
		return catalog.options();
	}
}

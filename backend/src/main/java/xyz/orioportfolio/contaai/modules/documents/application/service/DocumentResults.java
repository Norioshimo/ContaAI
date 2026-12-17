package xyz.orioportfolio.contaai.modules.documents.application.service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserNamesUseCase;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Arma los resultados con el nombre de quien cargó cada documento: una sola consulta a users por página. */
@Service
public class DocumentResults {

	private final GetUserNamesUseCase getUserNames;

	public DocumentResults(GetUserNamesUseCase getUserNames) {
		this.getUserNames = getUserNames;
	}

	public DocumentResult of(Document document) {
		Map<UUID, String> names = getUserNames.execute(Set.of(document.uploadedBy()));
		return DocumentResult.from(document, names.get(document.uploadedBy()));
	}

	public PageResult<DocumentResult> of(PageResult<Document> page) {
		Set<UUID> userIds = page.content().stream().map(Document::uploadedBy).collect(Collectors.toSet());
		Map<UUID, String> names = getUserNames.execute(userIds);
		return page.map(document -> DocumentResult.from(document, names.get(document.uploadedBy())));
	}
}

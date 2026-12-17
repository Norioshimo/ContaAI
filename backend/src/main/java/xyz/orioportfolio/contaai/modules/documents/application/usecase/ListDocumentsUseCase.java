package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentsQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.service.DocumentResults;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Página de documentos de la empresa, del más reciente al más antiguo, con filtros por estado y nombre. */
@Service
public class ListDocumentsUseCase {

	private final DocumentRepository documentRepository;
	private final DocumentResults documentResults;

	public ListDocumentsUseCase(DocumentRepository documentRepository, DocumentResults documentResults) {
		this.documentRepository = documentRepository;
		this.documentResults = documentResults;
	}

	@Transactional(readOnly = true)
	public PageResult<DocumentResult> execute(ListDocumentsQuery query) {
		DocumentStatus status = query.status() != null ? DocumentStatus.valueOf(query.status()) : null;
		return documentResults.of(documentRepository.search(query.companyId(), status, query.q(), query.page()));
	}
}

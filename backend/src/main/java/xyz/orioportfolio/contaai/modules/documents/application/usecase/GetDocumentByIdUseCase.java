package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.query.GetDocumentQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.service.DocumentResults;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;

/** Detalle de un documento de la empresa; uno de otra empresa no existe. */
@Service
public class GetDocumentByIdUseCase {

	private final DocumentRepository documentRepository;
	private final DocumentResults documentResults;

	public GetDocumentByIdUseCase(DocumentRepository documentRepository, DocumentResults documentResults) {
		this.documentRepository = documentRepository;
		this.documentResults = documentResults;
	}

	@Transactional(readOnly = true)
	public DocumentResult execute(GetDocumentQuery query) {
		return documentRepository.findByIdAndCompanyId(query.documentId(), query.companyId())
				.map(documentResults::of)
				.orElseThrow(() -> new DocumentNotFoundException(query.documentId()));
	}
}

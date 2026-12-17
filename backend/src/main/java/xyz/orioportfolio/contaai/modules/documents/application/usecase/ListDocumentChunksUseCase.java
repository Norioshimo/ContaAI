package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentChunkResult;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.shared.util.PageResult;

/** Página de chunks de un documento de la empresa, por {@code chunkIndex}; uno de otra empresa no existe. */
@Service
public class ListDocumentChunksUseCase {

	private final DocumentRepository documentRepository;
	private final DocumentChunkRepository chunkRepository;

	public ListDocumentChunksUseCase(DocumentRepository documentRepository, DocumentChunkRepository chunkRepository) {
		this.documentRepository = documentRepository;
		this.chunkRepository = chunkRepository;
	}

	@Transactional(readOnly = true)
	public PageResult<DocumentChunkResult> execute(ListDocumentChunksQuery query) {
		if (documentRepository.findByIdAndCompanyId(query.documentId(), query.companyId()).isEmpty()) {
			throw new DocumentNotFoundException(query.documentId());
		}
		return chunkRepository.findByDocument(query.companyId(), query.documentId(), query.page())
				.map(DocumentChunkResult::from);
	}
}

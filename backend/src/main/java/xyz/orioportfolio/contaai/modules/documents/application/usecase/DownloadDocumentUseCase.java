package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.query.GetDocumentQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentContent;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.FileStorage;

/** Abre el archivo de un documento de la empresa para descargarlo con su nombre original. */
@Service
public class DownloadDocumentUseCase {

	private final DocumentRepository documentRepository;
	private final FileStorage fileStorage;

	public DownloadDocumentUseCase(DocumentRepository documentRepository, FileStorage fileStorage) {
		this.documentRepository = documentRepository;
		this.fileStorage = fileStorage;
	}

	@Transactional(readOnly = true)
	public DocumentContent execute(GetDocumentQuery query) {
		Document document = documentRepository.findByIdAndCompanyId(query.documentId(), query.companyId())
				.orElseThrow(() -> new DocumentNotFoundException(query.documentId()));
		return new DocumentContent(document.filename().value(), document.mimeType(),
				fileStorage.load(document.storageKey()));
	}
}

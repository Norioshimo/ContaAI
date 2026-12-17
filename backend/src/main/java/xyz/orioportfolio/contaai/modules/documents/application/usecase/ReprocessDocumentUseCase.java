package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import java.time.Clock;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.command.ReprocessDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.service.DocumentResults;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;

/**
 * Vuelve a poner en cola un documento FAILED de la empresa, con los intentos en cero. Sus chunks anteriores (si
 * los hubiera) se reemplazan cuando termine el nuevo procesamiento.
 */
@Service
public class ReprocessDocumentUseCase {

	private final DocumentRepository documentRepository;
	private final DocumentResults documentResults;
	private final Clock clock;

	public ReprocessDocumentUseCase(DocumentRepository documentRepository, DocumentResults documentResults,
			Clock clock) {
		this.documentRepository = documentRepository;
		this.documentResults = documentResults;
		this.clock = clock;
	}

	@Transactional
	public DocumentResult execute(ReprocessDocumentCommand command) {
		Document document = documentRepository.findByIdAndCompanyId(command.documentId(), command.companyId())
				.orElseThrow(() -> new DocumentNotFoundException(command.documentId()));
		document.reprocess(clock.instant());
		return documentResults.of(documentRepository.save(document));
	}
}

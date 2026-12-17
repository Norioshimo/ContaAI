package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.command.DeleteDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.FileStorage;

/**
 * Elimina un documento de la empresa: primero la fila y luego el archivo. Si el archivo no existe o no se puede
 * borrar, solo queda un warning en el log (se acepta un archivo huérfano ocasional).
 */
@Service
public class DeleteDocumentUseCase {

	private static final Logger log = LoggerFactory.getLogger(DeleteDocumentUseCase.class);

	private final DocumentRepository documentRepository;
	private final FileStorage fileStorage;

	public DeleteDocumentUseCase(DocumentRepository documentRepository, FileStorage fileStorage) {
		this.documentRepository = documentRepository;
		this.fileStorage = fileStorage;
	}

	@Transactional
	public void execute(DeleteDocumentCommand command) {
		Document document = documentRepository.findByIdAndCompanyId(command.documentId(), command.companyId())
				.orElseThrow(() -> new DocumentNotFoundException(command.documentId()));
		document.ensureDeletable();
		documentRepository.delete(document.id(), document.companyId());
		try {
			fileStorage.delete(document.storageKey());
		}
		catch (RuntimeException ex) {
			log.warn("No se pudo borrar el archivo {} del documento {}", document.storageKey(), document.id(), ex);
		}
	}
}

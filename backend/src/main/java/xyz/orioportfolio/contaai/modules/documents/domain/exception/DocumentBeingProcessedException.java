package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.exception.ConflictException;

public class DocumentBeingProcessedException extends ConflictException {

	public DocumentBeingProcessedException(UUID id) {
		super("DOCUMENT_PROCESSING", "El documento " + id + " se está procesando y no se puede eliminar.");
	}
}

package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.ConflictException;

public class DocumentAlreadyExistsException extends ConflictException {

	public DocumentAlreadyExistsException(String existingFilename) {
		super("DOCUMENT_ALREADY_EXISTS", "El archivo ya fue cargado en la empresa como \"" + existingFilename + "\".");
	}
}

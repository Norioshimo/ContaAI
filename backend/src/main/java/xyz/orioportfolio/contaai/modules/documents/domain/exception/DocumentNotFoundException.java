package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.exception.NotFoundException;

public class DocumentNotFoundException extends NotFoundException {

	public DocumentNotFoundException(UUID id) {
		super("DOCUMENT_NOT_FOUND", "No existe el documento " + id + ".");
	}
}

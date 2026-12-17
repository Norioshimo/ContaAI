package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import java.util.UUID;

import xyz.orioportfolio.contaai.shared.exception.ConflictException;

public class DocumentNotFailedException extends ConflictException {

	public DocumentNotFailedException(UUID id) {
		super("DOCUMENT_NOT_FAILED", "Solo se puede reprocesar un documento en FAILED; el documento " + id
				+ " no lo está.");
	}
}

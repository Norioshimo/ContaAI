package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.DomainException;

public class EmptyFileException extends DomainException {

	public EmptyFileException() {
		super("DOCUMENT_EMPTY", "El archivo está vacío.");
	}
}

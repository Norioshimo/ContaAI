package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.DomainException;

/** El archivo no tiene texto que procesar; su mensaje queda como error del documento. */
public class NoExtractableTextException extends DomainException {

	public NoExtractableTextException() {
		super("DOCUMENT_NO_TEXT", "El documento no contiene texto extraíble (puede ser un PDF escaneado)");
	}
}

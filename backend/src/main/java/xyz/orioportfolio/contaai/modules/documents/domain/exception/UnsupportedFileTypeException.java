package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.DomainException;

public class UnsupportedFileTypeException extends DomainException {

	public UnsupportedFileTypeException(String extension) {
		super("DOCUMENT_UNSUPPORTED_TYPE", (extension == null || extension.isEmpty()
				? "El archivo no tiene extensión."
				: "El tipo de archivo ." + extension + " no está permitido.")
				+ " Solo se aceptan archivos PDF, DOCX y TXT.");
	}
}

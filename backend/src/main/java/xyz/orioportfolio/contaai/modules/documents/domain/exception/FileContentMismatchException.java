package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.shared.exception.DomainException;

public class FileContentMismatchException extends DomainException {

	public FileContentMismatchException(FileType expected, String detectedMimeType) {
		super("DOCUMENT_CONTENT_MISMATCH", "El contenido del archivo (" + detectedMimeType
				+ ") no corresponde a un archivo " + expected.name() + ".");
	}
}

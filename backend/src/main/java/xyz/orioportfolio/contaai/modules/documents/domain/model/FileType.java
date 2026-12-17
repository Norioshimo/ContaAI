package xyz.orioportfolio.contaai.modules.documents.domain.model;

import java.util.Arrays;
import java.util.Locale;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.FileContentMismatchException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.UnsupportedFileTypeException;

/** Tipos de archivo aceptados, con su extensión y el MIME real que se espera para ella. */
public enum FileType {

	PDF("pdf", "application/pdf"),
	DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
	TXT("txt", "text/plain");

	private final String extension;
	private final String mimeType;

	FileType(String extension, String mimeType) {
		this.extension = extension;
		this.mimeType = mimeType;
	}

	/** Tipo según la extensión del nombre (sin distinguir mayúsculas); rechaza cualquier otra. */
	public static FileType fromFilename(DocumentFilename filename) {
		String ext = filename.extension();
		return Arrays.stream(values())
				.filter(type -> type.extension.equals(ext))
				.findFirst()
				.orElseThrow(() -> new UnsupportedFileTypeException(ext));
	}

	/** Comprueba que el MIME detectado en el contenido sea el que corresponde a la extensión. */
	public void ensureMatches(String detectedMimeType) {
		if (!matches(detectedMimeType)) {
			throw new FileContentMismatchException(this, detectedMimeType);
		}
	}

	public boolean matches(String detectedMimeType) {
		if (detectedMimeType == null) {
			return false;
		}
		String base = detectedMimeType.split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
		return mimeType.equals(base);
	}

	public String extension() {
		return extension;
	}

	public String mimeType() {
		return mimeType;
	}
}

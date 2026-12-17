package xyz.orioportfolio.contaai.modules.documents.domain.model;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.UnsupportedFileTypeException;

/**
 * Nombre original de un documento, sanitizado: sin carpetas (ni {@code ../}), sin caracteres de control ni
 * reservados, en Unicode NFC y de hasta 255 caracteres conservando la extensión. Solo se muestra y se usa
 * al descargar; nunca forma parte de la ruta de almacenamiento.
 */
public record DocumentFilename(String value) {

	public static final int MAX_LENGTH = 255;

	private static final Pattern FORBIDDEN = Pattern.compile("[\\p{Cntrl}<>:\"|?*/\\\\]");

	public DocumentFilename {
		if (value == null || value.isBlank() || value.length() > MAX_LENGTH || FORBIDDEN.matcher(value).find()
				|| value.startsWith(".")) {
			throw new IllegalArgumentException("Nombre de documento inválido.");
		}
	}

	/** Sanitiza el nombre recibido del cliente. Si no queda nada utilizable, el tipo no se puede reconocer. */
	public static DocumentFilename sanitize(String raw) {
		String name = raw == null ? "" : Normalizer.normalize(raw, Normalizer.Form.NFC);
		name = name.replace('\\', '/');
		name = name.substring(name.lastIndexOf('/') + 1);
		name = FORBIDDEN.matcher(name).replaceAll("");
		name = name.strip();
		name = name.replaceFirst("^\\.+", "").strip();
		if (name.isEmpty()) {
			throw new UnsupportedFileTypeException("");
		}
		return new DocumentFilename(truncate(name));
	}

	/** Extensión en minúsculas, sin el punto; vacía si no tiene. */
	public String extension() {
		int dot = value.lastIndexOf('.');
		return dot < 0 ? "" : value.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	private static String truncate(String name) {
		if (name.length() <= MAX_LENGTH) {
			return name;
		}
		int dot = name.lastIndexOf('.');
		String ext = dot > 0 && name.length() - dot <= 10 ? name.substring(dot) : "";
		String base = name.substring(0, MAX_LENGTH - ext.length()).strip();
		return base + ext;
	}
}

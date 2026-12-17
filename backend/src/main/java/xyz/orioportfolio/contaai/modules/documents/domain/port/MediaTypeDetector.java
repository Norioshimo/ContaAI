package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.io.InputStream;

/** Detecta el MIME real de un archivo por su contenido (el nombre es solo una pista). */
public interface MediaTypeDetector {

	/**
	 * Devuelve el MIME detectado. El stream debe soportar {@code mark/reset}: se lee solo el comienzo y
	 * se deja en la posición en la que estaba.
	 */
	String detect(InputStream content, String filename);
}

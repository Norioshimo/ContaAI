package xyz.orioportfolio.contaai.modules.documents.infrastructure.detection;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import org.apache.tika.Tika;
import org.springframework.stereotype.Component;

import xyz.orioportfolio.contaai.modules.documents.domain.port.MediaTypeDetector;

/**
 * Detecta el MIME con Tika (solo tika-core): lee la firma del comienzo del archivo y usa el nombre como pista
 * solo cuando afina el tipo detectado (p. ej. un ZIP con nombre .docx). Un ejecutable renombrado a .pdf
 * se sigue detectando como ejecutable.
 */
@Component
public class TikaMediaTypeDetector implements MediaTypeDetector {

	private final Tika tika = new Tika();

	@Override
	public String detect(InputStream content, String filename) {
		if (!content.markSupported()) {
			throw new IllegalArgumentException("El stream debe soportar mark/reset para detectar su tipo.");
		}
		try {
			return tika.detect(content, filename);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("No se pudo leer el archivo para detectar su tipo.", ex);
		}
	}
}

package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.io.InputStream;
import java.util.List;

import xyz.orioportfolio.contaai.modules.documents.domain.model.ExtractedPage;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;

/** Extrae el texto de un archivo: una entrada por página en PDF y una sola, sin número, en DOCX y TXT. */
public interface TextExtractor {

	/** No cierra el stream. */
	List<ExtractedPage> extract(InputStream content, FileType type);
}

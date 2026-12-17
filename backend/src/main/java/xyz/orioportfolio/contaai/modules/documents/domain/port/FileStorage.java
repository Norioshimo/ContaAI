package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.io.InputStream;
import java.util.UUID;

/**
 * Almacenamiento de los archivos de los documentos. La clave es {@code {companyId}/{documentId}.{ext}}:
 * el nombre original nunca forma parte de la ruta.
 */
public interface FileStorage {

	/** Guarda el contenido (sin cerrar el stream) y devuelve la clave de almacenamiento. */
	String store(UUID companyId, UUID documentId, String extension, InputStream content);

	/** Abre el archivo guardado bajo la clave; quien lo recibe debe cerrarlo. */
	InputStream load(String storageKey);

	/** Borra el archivo. Si no existe, no falla. */
	void delete(String storageKey);
}

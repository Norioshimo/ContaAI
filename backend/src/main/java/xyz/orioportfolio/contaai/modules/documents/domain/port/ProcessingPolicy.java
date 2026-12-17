package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.time.Duration;

/** Parámetros del procesamiento de documentos (salen de la configuración). */
public interface ProcessingPolicy {

	/** Tamaño máximo de un chunk, en tokens. */
	int chunkSizeTokens();

	/** Tokens del final de un chunk que se repiten al comienzo del siguiente. */
	int chunkOverlapTokens();

	/** Intentos de procesamiento antes de dejar el documento en FAILED. */
	int maxAttempts();

	/** Tiempo tras el cual un documento en PROCESSING se da por interrumpido. */
	Duration staleAfter();
}

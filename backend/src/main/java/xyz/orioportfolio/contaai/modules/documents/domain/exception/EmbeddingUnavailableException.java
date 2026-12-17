package xyz.orioportfolio.contaai.modules.documents.domain.exception;

import xyz.orioportfolio.contaai.shared.exception.ServiceUnavailableException;

public class EmbeddingUnavailableException extends ServiceUnavailableException {

	public EmbeddingUnavailableException(Throwable cause) {
		super("EMBEDDING_UNAVAILABLE", "El servicio de búsqueda no está disponible en este momento.", cause);
	}
}

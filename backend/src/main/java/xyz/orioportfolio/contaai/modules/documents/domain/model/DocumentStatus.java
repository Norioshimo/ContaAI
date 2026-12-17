package xyz.orioportfolio.contaai.modules.documents.domain.model;

/**
 * Estado del procesamiento de un documento: PENDING → PROCESSING → COMPLETED, o de vuelta a PENDING para
 * reintentarse, o FAILED al agotar los intentos (ver los métodos de negocio de {@link Document}).
 */
public enum DocumentStatus {
	PENDING,
	PROCESSING,
	COMPLETED,
	FAILED
}

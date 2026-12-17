package xyz.orioportfolio.contaai.modules.documents.domain.model;

/** Estado del procesamiento de un documento. Al cargarse queda en PENDING; el resto lo maneja SPEC 05. */
public enum DocumentStatus {
	PENDING,
	PROCESSING,
	COMPLETED,
	FAILED
}

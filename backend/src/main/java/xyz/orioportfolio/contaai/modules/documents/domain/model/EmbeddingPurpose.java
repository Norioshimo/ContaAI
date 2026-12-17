package xyz.orioportfolio.contaai.modules.documents.domain.model;

/**
 * Para qué se genera un embedding: los chunks de un documento ({@link #DOCUMENT}) y las preguntas que se
 * buscan contra ellos ({@link #QUERY}, SPEC 06) se vectorizan de forma distinta.
 */
public enum EmbeddingPurpose {
	DOCUMENT,
	QUERY
}

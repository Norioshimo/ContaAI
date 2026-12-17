package xyz.orioportfolio.contaai.modules.chat.domain.model;

import java.util.UUID;

/** Fragmento de un documento de la empresa que se le da al modelo como contexto. */
public record ContextFragment(UUID chunkId, UUID documentId, String filename, Integer pageNumber, String content,
		double score) {
}

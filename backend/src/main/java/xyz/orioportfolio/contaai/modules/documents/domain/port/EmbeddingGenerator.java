package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.util.List;

import xyz.orioportfolio.contaai.modules.documents.domain.model.EmbeddingPurpose;

/** Genera los vectores de los textos, en el mismo orden en que se reciben. */
public interface EmbeddingGenerator {

	List<float[]> embed(List<String> texts, EmbeddingPurpose purpose);
}

package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.model.ScoredChunk;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

public interface DocumentChunkRepository {

	/** Borra los chunks que tuviera el documento y guarda los nuevos (al reprocesar no quedan duplicados). */
	void replaceAll(UUID documentId, List<DocumentChunk> chunks);

	/** Página de chunks del documento ordenada por {@code chunkIndex}; vacía si el documento es de otra empresa. */
	PageResult<DocumentChunk> findByDocument(UUID companyId, UUID documentId, PageQuery page);

	/**
	 * Los {@code topK} chunks de la empresa más parecidos al vector (similitud coseno), solo de documentos
	 * COMPLETED, del más al menos parecido.
	 */
	List<ScoredChunk> searchSimilar(UUID companyId, float[] vector, int topK);
}

package xyz.orioportfolio.contaai.modules.documents.domain.port;

import java.util.List;
import java.util.UUID;

import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

public interface DocumentChunkRepository {

	/** Borra los chunks que tuviera el documento y guarda los nuevos (al reprocesar no quedan duplicados). */
	void replaceAll(UUID documentId, List<DocumentChunk> chunks);

	/** Página de chunks del documento ordenada por {@code chunkIndex}; vacía si el documento es de otra empresa. */
	PageResult<DocumentChunk> findByDocument(UUID companyId, UUID documentId, PageQuery page);
}

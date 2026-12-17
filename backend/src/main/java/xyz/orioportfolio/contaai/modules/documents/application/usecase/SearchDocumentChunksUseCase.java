package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import xyz.orioportfolio.contaai.modules.documents.application.query.SearchChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.ChunkMatch;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.EmbeddingUnavailableException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.EmbeddingPurpose;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.EmbeddingGenerator;

/** Chunks de la empresa más parecidos a un texto, con similitud de al menos {@code minScore}. */
@Service
public class SearchDocumentChunksUseCase {

	private final EmbeddingGenerator embeddingGenerator;
	private final DocumentChunkRepository chunkRepository;

	public SearchDocumentChunksUseCase(EmbeddingGenerator embeddingGenerator, DocumentChunkRepository chunkRepository) {
		this.embeddingGenerator = embeddingGenerator;
		this.chunkRepository = chunkRepository;
	}

	@Transactional(readOnly = true)
	public List<ChunkMatch> execute(SearchChunksQuery query) {
		return chunkRepository.searchSimilar(query.companyId(), embed(query.text()), query.topK()).stream()
				.filter(chunk -> chunk.score() >= query.minScore())
				.map(ChunkMatch::from)
				.toList();
	}

	private float[] embed(String text) {
		try {
			return embeddingGenerator.embed(List.of(text), EmbeddingPurpose.QUERY).get(0);
		}
		catch (RuntimeException ex) {
			throw new EmbeddingUnavailableException(ex);
		}
	}
}

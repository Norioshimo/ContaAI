package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.application.query.SearchChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.ChunkMatch;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.EmbeddingUnavailableException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.EmbeddingPurpose;
import xyz.orioportfolio.contaai.modules.documents.domain.model.ScoredChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.EmbeddingGenerator;

class SearchDocumentChunksUseCaseTest {

	private final EmbeddingGenerator embeddingGenerator = mock(EmbeddingGenerator.class);
	private final DocumentChunkRepository chunkRepository = mock(DocumentChunkRepository.class);
	private final SearchDocumentChunksUseCase useCase = new SearchDocumentChunksUseCase(embeddingGenerator,
			chunkRepository);

	private final UUID companyId = UUID.randomUUID();
	private final float[] vector = { 1f, 0f };

	@Test
	void usaElEmbeddingDeConsultaYDescartaLoQueNoLlegaAlMinimo() {
		when(embeddingGenerator.embed(List.of("¿IVA?"), EmbeddingPurpose.QUERY)).thenReturn(List.of(vector));
		when(chunkRepository.searchSimilar(companyId, vector, 6))
				.thenReturn(List.of(scored("alto", 0.9), scored("justo", 0.55), scored("bajo", 0.54)));

		List<ChunkMatch> matches = useCase.execute(new SearchChunksQuery(companyId, "¿IVA?", 6, 0.55));

		assertThat(matches).extracting(ChunkMatch::content).containsExactly("alto", "justo");
	}

	@Test
	void siFallaElEmbeddingLanzaNoDisponible() {
		when(embeddingGenerator.embed(List.of("x"), EmbeddingPurpose.QUERY))
				.thenThrow(new IllegalStateException("cuota"));

		assertThatThrownBy(() -> useCase.execute(new SearchChunksQuery(companyId, "x", 6, 0.55)))
				.isInstanceOf(EmbeddingUnavailableException.class);
	}

	private static ScoredChunk scored(String content, double score) {
		return new ScoredChunk(UUID.randomUUID(), UUID.randomUUID(), "a.pdf", 1, content, score);
	}
}

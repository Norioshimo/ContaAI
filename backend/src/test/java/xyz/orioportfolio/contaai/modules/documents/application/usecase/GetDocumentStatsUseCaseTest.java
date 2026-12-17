package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentStats;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;

class GetDocumentStatsUseCaseTest {

	private final DocumentRepository repository = mock(DocumentRepository.class);
	private final GetDocumentStatsUseCase useCase = new GetDocumentStatsUseCase(repository);
	private final UUID company = UUID.randomUUID();

	@Test
	void sumaPendientesYEnProcesoYElTotalEsLaSuma() {
		when(repository.countByStatus(company)).thenReturn(Map.of(DocumentStatus.PENDING, 2L,
				DocumentStatus.PROCESSING, 1L, DocumentStatus.COMPLETED, 4L, DocumentStatus.FAILED, 3L));

		assertThat(useCase.execute(company)).isEqualTo(new DocumentStats(10, 4, 3, 3));
	}

	@Test
	void sinDocumentos_todoEnCero() {
		when(repository.countByStatus(company)).thenReturn(Map.of());

		assertThat(useCase.execute(company)).isEqualTo(new DocumentStats(0, 0, 0, 0));
	}
}

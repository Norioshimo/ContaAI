package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.ProcessingPolicy;

class RecoverStaleDocumentsUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");

	private final DocumentRepository documentRepository = mock(DocumentRepository.class);
	private final ProcessingPolicy policy = new ProcessingPolicy() {
		public int chunkSizeTokens() { return 800; }
		public int chunkOverlapTokens() { return 120; }
		public int maxAttempts() { return 3; }
		public Duration staleAfter() { return Duration.ofMinutes(15); }
	};
	private final RecoverStaleDocumentsUseCase useCase = new RecoverStaleDocumentsUseCase(documentRepository, policy,
			Clock.fixed(NOW, ZoneOffset.UTC));

	@Test
	void losColgadosVuelvenAPendingOQuedanFailedSiAgotaronLosIntentos() {
		Document conIntentos = processing(1);
		Document sinIntentos = processing(3);
		when(documentRepository.findStaleProcessing(NOW.minus(Duration.ofMinutes(15))))
				.thenReturn(List.of(conIntentos, sinIntentos));

		assertThat(useCase.execute()).isEqualTo(2);

		assertThat(conIntentos.status()).isEqualTo(DocumentStatus.PENDING);
		assertThat(sinIntentos.status()).isEqualTo(DocumentStatus.FAILED);
		assertThat(sinIntentos.errorMessage()).contains("se interrumpió");
		verify(documentRepository).save(conIntentos);
		verify(documentRepository).save(sinIntentos);
	}

	private static Document processing(int attempts) {
		UUID id = Document.newId();
		return Document.restore(id, UUID.randomUUID(), UUID.randomUUID(), DocumentFilename.sanitize("a.pdf"),
				FileType.PDF, "application/pdf", 10, "a".repeat(64), "c/" + id + ".pdf", DocumentStatus.PROCESSING,
				null, null, attempts, NOW.minus(Duration.ofMinutes(20)), null, NOW, NOW);
	}
}

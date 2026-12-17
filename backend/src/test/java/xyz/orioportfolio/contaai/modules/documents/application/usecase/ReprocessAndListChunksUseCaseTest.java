package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.application.command.ReprocessDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentChunksQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentChunkResult;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.service.DocumentResults;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFailedException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentChunk;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentChunkRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserNamesUseCase;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

class ReprocessAndListChunksUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");
	private static final UUID COMPANY_ID = UUID.randomUUID();

	private final DocumentRepository documentRepository = mock(DocumentRepository.class);
	private final DocumentChunkRepository chunkRepository = mock(DocumentChunkRepository.class);
	private final GetUserNamesUseCase getUserNames = mock(GetUserNamesUseCase.class);
	private final ReprocessDocumentUseCase reprocess = new ReprocessDocumentUseCase(documentRepository,
			new DocumentResults(getUserNames), Clock.fixed(NOW, ZoneOffset.UTC));
	private final ListDocumentChunksUseCase listChunks = new ListDocumentChunksUseCase(documentRepository,
			chunkRepository);

	@Test
	void reprocess_documentoFallido_quedaPendiente() {
		Document failed = document(DocumentStatus.FAILED);
		when(documentRepository.findByIdAndCompanyId(failed.id(), COMPANY_ID)).thenReturn(Optional.of(failed));
		when(documentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
		when(getUserNames.execute(anySet())).thenReturn(Map.of());

		DocumentResult result = reprocess.execute(new ReprocessDocumentCommand(COMPANY_ID, failed.id()));

		assertThat(result.status()).isEqualTo("PENDING");
		assertThat(result.attempts()).isZero();
		verify(documentRepository).save(failed);
	}

	@Test
	void reprocess_documentoCompletado_lanzaNotFailed() {
		Document completed = document(DocumentStatus.COMPLETED);
		when(documentRepository.findByIdAndCompanyId(completed.id(), COMPANY_ID)).thenReturn(Optional.of(completed));

		assertThatThrownBy(() -> reprocess.execute(new ReprocessDocumentCommand(COMPANY_ID, completed.id())))
				.isInstanceOf(DocumentNotFailedException.class);
		verify(documentRepository, never()).save(any());
	}

	@Test
	void reprocess_deOtraEmpresa_lanzaNotFound() {
		when(documentRepository.findByIdAndCompanyId(any(), any())).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reprocess.execute(new ReprocessDocumentCommand(COMPANY_ID, UUID.randomUUID())))
				.isInstanceOf(DocumentNotFoundException.class);
	}

	@Test
	void listChunks_devuelveLosChunksDelDocumento() {
		Document document = document(DocumentStatus.COMPLETED);
		PageQuery page = PageQuery.of(0, 20);
		DocumentChunk chunk = DocumentChunk.create(document, 0, "Texto", 1, 3, new float[] { 1f }, NOW);
		when(documentRepository.findByIdAndCompanyId(document.id(), COMPANY_ID)).thenReturn(Optional.of(document));
		when(chunkRepository.findByDocument(COMPANY_ID, document.id(), page))
				.thenReturn(PageResult.of(List.of(chunk), page, 1));

		PageResult<DocumentChunkResult> result = listChunks.execute(
				new ListDocumentChunksQuery(COMPANY_ID, document.id(), page));

		assertThat(result.content()).containsExactly(new DocumentChunkResult(chunk.id(), 0, 1, 3, "Texto"));
	}

	@Test
	void listChunks_documentoDeOtraEmpresa_lanzaNotFound() {
		when(documentRepository.findByIdAndCompanyId(any(), any())).thenReturn(Optional.empty());

		assertThatThrownBy(() -> listChunks.execute(
				new ListDocumentChunksQuery(COMPANY_ID, UUID.randomUUID(), PageQuery.of(0, 20))))
				.isInstanceOf(DocumentNotFoundException.class);
		verifyNoInteractions(chunkRepository);
	}

	private static Document document(DocumentStatus status) {
		UUID id = Document.newId();
		return Document.restore(id, COMPANY_ID, UUID.randomUUID(), DocumentFilename.sanitize("a.pdf"), FileType.PDF,
				"application/pdf", 10, "a".repeat(64), COMPANY_ID + "/" + id + ".pdf", status, 4, "error", 3, NOW,
				NOW, NOW, NOW);
	}
}

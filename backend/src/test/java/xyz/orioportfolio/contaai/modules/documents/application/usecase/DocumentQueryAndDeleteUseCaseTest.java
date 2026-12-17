package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import xyz.orioportfolio.contaai.modules.documents.application.command.DeleteDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.query.GetDocumentQuery;
import xyz.orioportfolio.contaai.modules.documents.application.query.ListDocumentsQuery;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentContent;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.service.DocumentResults;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentBeingProcessedException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFoundException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.FileStorage;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserNamesUseCase;
import xyz.orioportfolio.contaai.shared.util.PageQuery;
import xyz.orioportfolio.contaai.shared.util.PageResult;

class DocumentQueryAndDeleteUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");
	private static final UUID COMPANY_ID = UUID.randomUUID();
	private static final UUID ANA = UUID.randomUUID();
	private static final UUID LUIS = UUID.randomUUID();

	private final DocumentRepository repository = mock(DocumentRepository.class);
	private final FileStorage storage = mock(FileStorage.class);
	private final GetUserNamesUseCase getUserNames = mock(GetUserNamesUseCase.class);
	private DocumentResults results;

	@BeforeEach
	void setUp() {
		results = new DocumentResults(getUserNames);
		when(getUserNames.execute(any())).thenReturn(Map.of(ANA, "Ana", LUIS, "Luis"));
	}

	@Test
	void list_filtraPorEstadoYPideLosNombresEnUnaSolaConsulta() {
		Document a = document(ANA, DocumentStatus.PENDING);
		Document b = document(LUIS, DocumentStatus.PENDING);
		Document c = document(ANA, DocumentStatus.PENDING);
		PageQuery page = PageQuery.of(0, 20);
		when(repository.search(COMPANY_ID, DocumentStatus.PENDING, "fac", page))
				.thenReturn(PageResult.of(List.of(a, b, c), page, 3));

		PageResult<DocumentResult> result = new ListDocumentsUseCase(repository, results)
				.execute(new ListDocumentsQuery(COMPANY_ID, "PENDING", "fac", page));

		assertThat(result.content()).extracting(DocumentResult::uploadedByName).containsExactly("Ana", "Luis", "Ana");
		verify(getUserNames).execute(Set.of(ANA, LUIS));
	}

	@Test
	void get_deOtraEmpresa_lanzaNotFound() {
		UUID id = UUID.randomUUID();
		when(repository.findByIdAndCompanyId(id, COMPANY_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> new GetDocumentByIdUseCase(repository, results)
				.execute(new GetDocumentQuery(COMPANY_ID, id)))
				.isInstanceOf(DocumentNotFoundException.class)
				.extracting("code").isEqualTo("DOCUMENT_NOT_FOUND");
	}

	@Test
	void get_devuelveElDetalleConElNombreDeQuienLoCargo() {
		Document document = document(LUIS, DocumentStatus.PENDING);
		when(repository.findByIdAndCompanyId(document.id(), COMPANY_ID)).thenReturn(Optional.of(document));

		DocumentResult result = new GetDocumentByIdUseCase(repository, results)
				.execute(new GetDocumentQuery(COMPANY_ID, document.id()));

		assertThat(result.id()).isEqualTo(document.id());
		assertThat(result.uploadedById()).isEqualTo(LUIS);
		assertThat(result.uploadedByName()).isEqualTo("Luis");
	}

	@Test
	void download_abreElArchivoConSuNombreYMime() {
		Document document = document(ANA, DocumentStatus.COMPLETED);
		when(repository.findByIdAndCompanyId(document.id(), COMPANY_ID)).thenReturn(Optional.of(document));
		ByteArrayInputStream bytes = new ByteArrayInputStream(new byte[] { 1 });
		when(storage.load(document.storageKey())).thenReturn(bytes);

		DocumentContent content = new DownloadDocumentUseCase(repository, storage)
				.execute(new GetDocumentQuery(COMPANY_ID, document.id()));

		assertThat(content.filename()).isEqualTo("Políticas IVA.pdf");
		assertThat(content.mimeType()).isEqualTo("application/pdf");
		assertThat(content.content()).isSameAs(bytes);
	}

	@Test
	void download_deOtraEmpresa_lanzaNotFoundSinAbrirArchivos() {
		UUID id = UUID.randomUUID();
		when(repository.findByIdAndCompanyId(id, COMPANY_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> new DownloadDocumentUseCase(repository, storage)
				.execute(new GetDocumentQuery(COMPANY_ID, id))).isInstanceOf(DocumentNotFoundException.class);
		verify(storage, never()).load(anyString());
	}

	@Test
	void delete_borraLaFilaYLuegoElArchivo() {
		Document document = document(ANA, DocumentStatus.FAILED);
		when(repository.findByIdAndCompanyId(document.id(), COMPANY_ID)).thenReturn(Optional.of(document));

		new DeleteDocumentUseCase(repository, storage).execute(new DeleteDocumentCommand(COMPANY_ID, document.id()));

		InOrder order = inOrder(repository, storage);
		order.verify(repository).delete(document.id(), COMPANY_ID);
		order.verify(storage).delete(document.storageKey());
	}

	@Test
	void delete_enProcesamiento_lanzaConflictoSinBorrar() {
		Document document = document(ANA, DocumentStatus.PROCESSING);
		when(repository.findByIdAndCompanyId(document.id(), COMPANY_ID)).thenReturn(Optional.of(document));

		assertThatThrownBy(() -> new DeleteDocumentUseCase(repository, storage)
				.execute(new DeleteDocumentCommand(COMPANY_ID, document.id())))
				.isInstanceOf(DocumentBeingProcessedException.class);
		verify(repository, never()).delete(any(), any());
		verify(storage, never()).delete(anyString());
	}

	@Test
	void delete_siFallaElBorradoDelArchivo_soloRegistraWarning() {
		Document document = document(ANA, DocumentStatus.PENDING);
		when(repository.findByIdAndCompanyId(document.id(), COMPANY_ID)).thenReturn(Optional.of(document));
		doThrow(new IllegalStateException("disco")).when(storage).delete(document.storageKey());

		assertThatCode(() -> new DeleteDocumentUseCase(repository, storage)
				.execute(new DeleteDocumentCommand(COMPANY_ID, document.id()))).doesNotThrowAnyException();
		verify(repository).delete(document.id(), COMPANY_ID);
	}

	@Test
	void delete_deOtraEmpresa_lanzaNotFound() {
		UUID id = UUID.randomUUID();
		when(repository.findByIdAndCompanyId(id, COMPANY_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> new DeleteDocumentUseCase(repository, storage)
				.execute(new DeleteDocumentCommand(COMPANY_ID, id))).isInstanceOf(DocumentNotFoundException.class);
		verify(repository, never()).delete(any(), any());
	}

	private static Document document(UUID uploadedBy, DocumentStatus status) {
		UUID id = Document.newId();
		return Document.restore(id, COMPANY_ID, uploadedBy, DocumentFilename.sanitize("Políticas IVA.pdf"),
				FileType.PDF, "application/pdf", 100, "b".repeat(64), COMPANY_ID + "/" + id + ".pdf", status, null,
				null, 0, null, null, NOW, NOW);
	}
}

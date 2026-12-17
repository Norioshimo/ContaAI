package xyz.orioportfolio.contaai.modules.documents.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import xyz.orioportfolio.contaai.modules.documents.DocumentSamples;
import xyz.orioportfolio.contaai.modules.documents.application.command.UploadDocumentCommand;
import xyz.orioportfolio.contaai.modules.documents.application.result.DocumentResult;
import xyz.orioportfolio.contaai.modules.documents.application.service.DocumentResults;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentAlreadyExistsException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.EmptyFileException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.FileContentMismatchException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.UnsupportedFileTypeException;
import xyz.orioportfolio.contaai.modules.documents.domain.model.Document;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentFilename;
import xyz.orioportfolio.contaai.modules.documents.domain.model.DocumentStatus;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.port.DocumentRepository;
import xyz.orioportfolio.contaai.modules.documents.domain.port.FileStorage;
import xyz.orioportfolio.contaai.modules.documents.domain.port.MediaTypeDetector;
import xyz.orioportfolio.contaai.modules.users.application.usecase.GetUserNamesUseCase;

class UploadDocumentUseCaseTest {

	private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");
	private static final UUID COMPANY_ID = UUID.randomUUID();
	private static final UUID USER_ID = UUID.randomUUID();

	private final DocumentRepository repository = mock(DocumentRepository.class);
	private final FileStorage storage = mock(FileStorage.class);
	private final MediaTypeDetector detector = mock(MediaTypeDetector.class);
	private final GetUserNamesUseCase getUserNames = mock(GetUserNamesUseCase.class);
	private final ByteArrayOutputStream stored = new ByteArrayOutputStream();

	private UploadDocumentUseCase useCase;

	@BeforeEach
	void setUp() {
		useCase = new UploadDocumentUseCase(repository, storage, detector, new DocumentResults(getUserNames),
				Clock.fixed(NOW, ZoneOffset.UTC));
		when(getUserNames.execute(any())).thenReturn(Map.of(USER_ID, "Ana"));
		when(repository.findByChecksum(any(), anyString())).thenReturn(Optional.empty());
		when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
		when(storage.store(any(), any(), anyString(), any())).thenAnswer(inv -> {
			inv.<InputStream>getArgument(3).transferTo(stored);
			return COMPANY_ID + "/" + inv.getArgument(1) + "." + inv.getArgument(2);
		});
	}

	@Test
	void pdfValido_loGuardaYRegistraPendiente() {
		byte[] pdf = DocumentSamples.pdf("ok");
		when(detector.detect(any(), eq("Políticas IVA.pdf"))).thenReturn("application/pdf");

		DocumentResult result = useCase.execute(command("Políticas IVA.pdf", pdf));

		assertThat(result.status()).isEqualTo("PENDING");
		assertThat(result.filename()).isEqualTo("Políticas IVA.pdf");
		assertThat(result.fileType()).isEqualTo("PDF");
		assertThat(result.uploadedByName()).isEqualTo("Ana");
		assertThat(stored.toByteArray()).isEqualTo(pdf);

		ArgumentCaptor<Document> saved = ArgumentCaptor.forClass(Document.class);
		verify(repository).save(saved.capture());
		Document document = saved.getValue();
		assertThat(document.checksumSha256()).isEqualTo(DocumentSamples.sha256(pdf));
		assertThat(document.storageKey()).isEqualTo(COMPANY_ID + "/" + document.id() + ".pdf");
		assertThat(document.companyId()).isEqualTo(COMPANY_ID);
		assertThat(document.uploadedBy()).isEqualTo(USER_ID);
		assertThat(document.mimeType()).isEqualTo("application/pdf");
		assertThat(document.fileSize()).isEqualTo(pdf.length);
		assertThat(document.status()).isEqualTo(DocumentStatus.PENDING);
		assertThat(document.createdAt()).isEqualTo(NOW);
	}

	@Test
	void nombreConTraversal_noAlteraLaClave() {
		when(detector.detect(any(), anyString())).thenReturn("application/pdf");

		DocumentResult result = useCase.execute(command("../../etc/factura.pdf", DocumentSamples.pdf("x")));

		assertThat(result.filename()).isEqualTo("factura.pdf");
		verify(storage).store(eq(COMPANY_ID), eq(result.id()), eq("pdf"), any());
	}

	@Test
	void extensionNoPermitida_lanzaUnsupportedSinTocarNada() {
		assertThatThrownBy(() -> useCase.execute(command("factura.exe", DocumentSamples.exe())))
				.isInstanceOf(UnsupportedFileTypeException.class);
		verifyNoInteractions(storage, repository, detector);
	}

	@Test
	void archivoVacio_lanzaEmptyFile() {
		assertThatThrownBy(() -> useCase.execute(command("vacio.txt", new byte[0])))
				.isInstanceOf(EmptyFileException.class);
		verifyNoInteractions(storage, repository);
	}

	@Test
	void mimeQueNoCoincide_lanzaMismatchSinGuardar() {
		when(detector.detect(any(), anyString())).thenReturn("application/x-msdownload");

		assertThatThrownBy(() -> useCase.execute(command("factura.pdf", DocumentSamples.exe())))
				.isInstanceOf(FileContentMismatchException.class);
		verifyNoInteractions(storage, repository);
	}

	@Test
	void duplicado_lanzaConflictoYBorraElArchivo() {
		byte[] pdf = DocumentSamples.pdf("dup");
		when(detector.detect(any(), anyString())).thenReturn("application/pdf");
		Document existing = Document.create(Document.newId(), COMPANY_ID, USER_ID,
				DocumentFilename.sanitize("Original.pdf"), FileType.PDF, "application/pdf", pdf.length,
				DocumentSamples.sha256(pdf), "k", NOW);
		when(repository.findByChecksum(COMPANY_ID, DocumentSamples.sha256(pdf))).thenReturn(Optional.of(existing));

		assertThatThrownBy(() -> useCase.execute(command("copia.pdf", pdf)))
				.isInstanceOf(DocumentAlreadyExistsException.class)
				.hasMessageContaining("Original.pdf");

		ArgumentCaptor<UUID> documentId = ArgumentCaptor.forClass(UUID.class);
		verify(storage).store(eq(COMPANY_ID), documentId.capture(), eq("pdf"), any());
		verify(storage).delete(COMPANY_ID + "/" + documentId.getValue() + ".pdf");
	}

	@Test
	void siFallaLaBase_borraElArchivo() {
		when(detector.detect(any(), anyString())).thenReturn("text/plain");
		when(repository.save(any())).thenThrow(new IllegalStateException("db caída"));

		assertThatThrownBy(() -> useCase.execute(command("nota.txt", DocumentSamples.txt("hola"))))
				.isInstanceOf(IllegalStateException.class);

		ArgumentCaptor<UUID> documentId = ArgumentCaptor.forClass(UUID.class);
		verify(storage).store(eq(COMPANY_ID), documentId.capture(), eq("txt"), any());
		verify(storage).delete(COMPANY_ID + "/" + documentId.getValue() + ".txt");
	}

	private static UploadDocumentCommand command(String filename, byte[] content) {
		return new UploadDocumentCommand(COMPANY_ID, USER_ID, filename, content.length,
				new ByteArrayInputStream(content));
	}
}

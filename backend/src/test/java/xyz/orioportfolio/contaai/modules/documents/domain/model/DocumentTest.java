package xyz.orioportfolio.contaai.modules.documents.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentBeingProcessedException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentNotFailedException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.EmptyFileException;

class DocumentTest {

	static final String CHECKSUM = "a".repeat(64);
	private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");

	@Test
	void create_quedaPendienteSinIntentos() {
		UUID id = Document.newId();
		Document document = Document.create(id, UUID.randomUUID(), UUID.randomUUID(),
				DocumentFilename.sanitize("Políticas IVA.pdf"), FileType.PDF, "application/pdf", 1024, CHECKSUM,
				"c/" + id + ".pdf", NOW);

		assertThat(document.id()).isEqualTo(id);
		assertThat(document.status()).isEqualTo(DocumentStatus.PENDING);
		assertThat(document.attempts()).isZero();
		assertThat(document.totalChunks()).isNull();
		assertThat(document.processedAt()).isNull();
		assertThat(document.createdAt()).isEqualTo(NOW);
		assertThat(document.updatedAt()).isEqualTo(NOW);
	}

	@Test
	void create_archivoVacio_lanzaEmptyFile() {
		assertThatThrownBy(() -> pdf(0)).isInstanceOf(EmptyFileException.class)
				.extracting("code").isEqualTo("DOCUMENT_EMPTY");
	}

	@Test
	void create_checksumInvalido_falla() {
		assertThatThrownBy(() -> Document.create(Document.newId(), UUID.randomUUID(), UUID.randomUUID(),
				DocumentFilename.sanitize("a.pdf"), FileType.PDF, "application/pdf", 10, "XYZ", "k", NOW))
				.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void ensureDeletable_enProcesamiento_lanzaConflicto() {
		Document processing = withStatus(DocumentStatus.PROCESSING);

		assertThatThrownBy(processing::ensureDeletable).isInstanceOf(DocumentBeingProcessedException.class)
				.extracting("code").isEqualTo("DOCUMENT_PROCESSING");
	}

	@Test
	void ensureDeletable_otrosEstados_noFalla() {
		for (DocumentStatus status : new DocumentStatus[] { DocumentStatus.PENDING, DocumentStatus.COMPLETED,
				DocumentStatus.FAILED }) {
			assertThatCode(withStatus(status)::ensureDeletable).doesNotThrowAnyException();
		}
	}

	@Test
	void startProcessing_pasaAProcessingYCuentaElIntento() {
		Document document = pdf(10);
		Instant later = NOW.plusSeconds(5);

		document.startProcessing(later);

		assertThat(document.status()).isEqualTo(DocumentStatus.PROCESSING);
		assertThat(document.attempts()).isEqualTo(1);
		assertThat(document.processingStartedAt()).isEqualTo(later);
		assertThat(document.updatedAt()).isEqualTo(later);
	}

	@Test
	void startProcessing_siNoEstaPendiente_falla() {
		assertThatThrownBy(() -> withStatus(DocumentStatus.COMPLETED).startProcessing(NOW))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void complete_quedaCompletadoConSusChunksYSinError() {
		Document document = pdf(10);
		document.startProcessing(NOW);
		document.fail("timeout", 3, NOW);
		document.startProcessing(NOW);
		Instant later = NOW.plusSeconds(30);

		document.complete(7, later);

		assertThat(document.status()).isEqualTo(DocumentStatus.COMPLETED);
		assertThat(document.totalChunks()).isEqualTo(7);
		assertThat(document.errorMessage()).isNull();
		assertThat(document.processedAt()).isEqualTo(later);
		assertThat(document.attempts()).isEqualTo(2);
	}

	@Test
	void complete_siNoEstaProcesando_falla() {
		assertThatThrownBy(() -> pdf(10).complete(3, NOW)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void fail_conIntentosRestantes_vuelveAPendingConElError() {
		Document document = pdf(10);
		document.startProcessing(NOW);

		document.fail("Gemini no respondió", 3, NOW);

		assertThat(document.status()).isEqualTo(DocumentStatus.PENDING);
		assertThat(document.errorMessage()).isEqualTo("Gemini no respondió");
		assertThat(document.processedAt()).isNull();
	}

	@Test
	void fail_alAgotarLosIntentos_quedaFailed() {
		Document document = pdf(10);
		for (int i = 0; i < 3; i++) {
			document.startProcessing(NOW);
			document.fail("error " + (i + 1), 3, NOW);
		}

		assertThat(document.status()).isEqualTo(DocumentStatus.FAILED);
		assertThat(document.attempts()).isEqualTo(3);
		assertThat(document.errorMessage()).isEqualTo("error 3");
		assertThat(document.processedAt()).isEqualTo(NOW);
	}

	@Test
	void fail_recortaElMensajeA1000Caracteres() {
		Document document = pdf(10);
		document.startProcessing(NOW);

		document.fail("x".repeat(1500), 1, NOW);

		assertThat(document.errorMessage()).hasSize(Document.MAX_ERROR_LENGTH);
	}

	@Test
	void fail_siNoEstaProcesando_falla() {
		assertThatThrownBy(() -> pdf(10).fail("x", 3, NOW)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void reprocess_deFailed_vuelveAPendingConLosIntentosEnCero() {
		Document document = pdf(10);
		document.startProcessing(NOW);
		document.fail("sin texto", 1, NOW);

		document.reprocess(NOW.plusSeconds(60));

		assertThat(document.status()).isEqualTo(DocumentStatus.PENDING);
		assertThat(document.attempts()).isZero();
		assertThat(document.errorMessage()).isNull();
		assertThat(document.processedAt()).isNull();
		assertThat(document.processingStartedAt()).isNull();
		assertThat(document.updatedAt()).isEqualTo(NOW.plusSeconds(60));
	}

	@Test
	void reprocess_siNoEstaFailed_lanzaDocumentNotFailed() {
		for (DocumentStatus status : new DocumentStatus[] { DocumentStatus.PENDING, DocumentStatus.PROCESSING,
				DocumentStatus.COMPLETED }) {
			assertThatThrownBy(() -> withStatus(status).reprocess(NOW))
					.isInstanceOf(DocumentNotFailedException.class)
					.extracting("code").isEqualTo("DOCUMENT_NOT_FAILED");
		}
	}

	private static Document pdf(long size) {
		UUID id = Document.newId();
		return Document.create(id, UUID.randomUUID(), UUID.randomUUID(), DocumentFilename.sanitize("a.pdf"),
				FileType.PDF, "application/pdf", size, CHECKSUM, "c/" + id + ".pdf", NOW);
	}

	private static Document withStatus(DocumentStatus status) {
		UUID id = Document.newId();
		return Document.restore(id, UUID.randomUUID(), UUID.randomUUID(), DocumentFilename.sanitize("a.pdf"),
				FileType.PDF, "application/pdf", 10, CHECKSUM, "c/" + id + ".pdf", status, null, null, 1, null, null,
				NOW, NOW);
	}
}

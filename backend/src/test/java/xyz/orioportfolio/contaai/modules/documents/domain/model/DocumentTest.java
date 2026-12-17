package xyz.orioportfolio.contaai.modules.documents.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.DocumentBeingProcessedException;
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

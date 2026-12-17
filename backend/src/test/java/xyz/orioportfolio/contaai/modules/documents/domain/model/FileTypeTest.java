package xyz.orioportfolio.contaai.modules.documents.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.FileContentMismatchException;
import xyz.orioportfolio.contaai.modules.documents.domain.exception.UnsupportedFileTypeException;

class FileTypeTest {

	@Test
	void fromFilename_extensionesPermitidas() {
		assertThat(FileType.fromFilename(DocumentFilename.sanitize("a.pdf"))).isEqualTo(FileType.PDF);
		assertThat(FileType.fromFilename(DocumentFilename.sanitize("a.DOCX"))).isEqualTo(FileType.DOCX);
		assertThat(FileType.fromFilename(DocumentFilename.sanitize("a.txt"))).isEqualTo(FileType.TXT);
	}

	@Test
	void fromFilename_otraExtension_lanzaUnsupported() {
		assertThatThrownBy(() -> FileType.fromFilename(DocumentFilename.sanitize("factura.exe")))
				.isInstanceOf(UnsupportedFileTypeException.class)
				.extracting("code").isEqualTo("DOCUMENT_UNSUPPORTED_TYPE");
		assertThatThrownBy(() -> FileType.fromFilename(DocumentFilename.sanitize("factura")))
				.isInstanceOf(UnsupportedFileTypeException.class);
	}

	@Test
	void ensureMatches_mimeEsperado_noFalla() {
		assertThatCode(() -> FileType.PDF.ensureMatches("application/pdf")).doesNotThrowAnyException();
		assertThatCode(() -> FileType.TXT.ensureMatches("text/plain; charset=UTF-8")).doesNotThrowAnyException();
		assertThatCode(() -> FileType.DOCX
				.ensureMatches("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
				.doesNotThrowAnyException();
	}

	@Test
	void ensureMatches_mimeDistinto_lanzaMismatch() {
		assertThatThrownBy(() -> FileType.PDF.ensureMatches("application/x-msdownload"))
				.isInstanceOf(FileContentMismatchException.class)
				.extracting("code").isEqualTo("DOCUMENT_CONTENT_MISMATCH");
		assertThatThrownBy(() -> FileType.DOCX.ensureMatches("application/zip"))
				.isInstanceOf(FileContentMismatchException.class);
		assertThatThrownBy(() -> FileType.TXT.ensureMatches(null)).isInstanceOf(FileContentMismatchException.class);
	}
}

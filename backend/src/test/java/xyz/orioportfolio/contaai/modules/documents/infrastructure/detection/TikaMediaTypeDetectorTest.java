package xyz.orioportfolio.contaai.modules.documents.infrastructure.detection;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.DocumentSamples;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;

class TikaMediaTypeDetectorTest {

	private final TikaMediaTypeDetector detector = new TikaMediaTypeDetector();

	@Test
	void detectaPdf() {
		assertThat(FileType.PDF.matches(detect(DocumentSamples.pdf("x"), "a.pdf"))).isTrue();
	}

	@Test
	void detectaDocx() {
		assertThat(FileType.DOCX.matches(detect(DocumentSamples.docx(), "a.docx"))).isTrue();
	}

	@Test
	void detectaTxtConTildes() {
		assertThat(FileType.TXT.matches(detect(DocumentSamples.txt("Políticas de IVA: 18 %\n"), "a.txt"))).isTrue();
	}

	@Test
	void ejecutableRenombradoAPdf_noEsPdf() {
		assertThat(FileType.PDF.matches(detect(DocumentSamples.exe(), "factura.pdf"))).isFalse();
	}

	@Test
	void pdfRenombradoADocx_noEsDocx() {
		assertThat(FileType.DOCX.matches(detect(DocumentSamples.pdf("x"), "a.docx"))).isFalse();
	}

	@Test
	void dejaElStreamEnSuPosicion() throws Exception {
		byte[] content = DocumentSamples.pdf("x");
		InputStream in = new BufferedInputStream(new ByteArrayInputStream(content));

		detector.detect(in, "a.pdf");

		assertThat(in.readAllBytes()).isEqualTo(content);
	}

	private String detect(byte[] content, String filename) {
		return detector.detect(new BufferedInputStream(new ByteArrayInputStream(content)), filename);
	}
}

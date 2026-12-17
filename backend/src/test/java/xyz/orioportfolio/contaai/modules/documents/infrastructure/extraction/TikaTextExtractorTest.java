package xyz.orioportfolio.contaai.modules.documents.infrastructure.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.DocumentSamples;
import xyz.orioportfolio.contaai.modules.documents.domain.model.ExtractedPage;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;

class TikaTextExtractorTest {

	private final TikaTextExtractor extractor = new TikaTextExtractor();

	@Test
	void pdf_devuelveUnaEntradaPorPaginaConSuNumero() throws IOException {
		List<ExtractedPage> pages;
		try (InputStream pdf = resource("docs/tres-paginas.pdf")) {
			pages = extractor.extract(pdf, FileType.PDF);
		}

		assertThat(pages).extracting(ExtractedPage::pageNumber).containsExactly(1, 2, 3);
		assertThat(pages.get(0).text()).contains("Pagina uno").contains("transferir el control")
				.doesNotContain("Pagina dos");
		assertThat(pages.get(1).text()).contains("Pagina dos").contains("inventarios").doesNotContain("Pagina tres");
		assertThat(pages.get(2).text()).contains("Pagina tres").contains("linea recta");
	}

	@Test
	void pdfSinTexto_devuelvePaginasVacias() throws IOException {
		List<ExtractedPage> pages;
		try (InputStream pdf = resource("docs/sin-texto.pdf")) {
			pages = extractor.extract(pdf, FileType.PDF);
		}

		assertThat(pages).allSatisfy(page -> assertThat(page.text()).isBlank());
	}

	@Test
	void docx_devuelveUnaEntradaSinNumeroDePagina() {
		List<ExtractedPage> pages = extractor.extract(new ByteArrayInputStream(DocumentSamples.docx()), FileType.DOCX);

		assertThat(pages).singleElement().satisfies(page -> {
			assertThat(page.pageNumber()).isNull();
			assertThat(page.text()).contains("Hola");
		});
	}

	@Test
	void txt_devuelveUnaEntradaSinNumeroYConservaLosParrafos() {
		byte[] txt = DocumentSamples.txt("Primer párrafo del IVA.\n\nSegundo párrafo, con ñ y tildes.");

		List<ExtractedPage> pages = extractor.extract(new ByteArrayInputStream(txt), FileType.TXT);

		assertThat(pages).singleElement().satisfies(page -> {
			assertThat(page.pageNumber()).isNull();
			assertThat(page.text()).contains("Primer párrafo del IVA.").contains("Segundo párrafo, con ñ y tildes.");
			assertThat(page.text()).containsPattern("IVA\\.\\s*\\n\\s*\\n\\s*Segundo");
		});
	}

	@Test
	void noCierraElStream() throws IOException {
		CloseTrackingStream stream = new CloseTrackingStream(DocumentSamples.txt("hola"));

		extractor.extract(stream, FileType.TXT);

		assertThat(stream.closed).isFalse();
	}

	private static InputStream resource(String path) {
		InputStream stream = TikaTextExtractorTest.class.getClassLoader().getResourceAsStream(path);
		assertThat(stream).as(path).isNotNull();
		return stream;
	}

	private static final class CloseTrackingStream extends ByteArrayInputStream {

		private boolean closed;

		CloseTrackingStream(byte[] bytes) {
			super(bytes);
		}

		@Override
		public void close() throws IOException {
			closed = true;
			super.close();
		}
	}
}

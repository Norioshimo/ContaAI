package xyz.orioportfolio.contaai.modules.documents.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.text.Normalizer;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.domain.exception.UnsupportedFileTypeException;

class DocumentFilenameTest {

	@Test
	void conservaTildesYEspacios() {
		assertThat(DocumentFilename.sanitize("Políticas IVA.pdf").value()).isEqualTo("Políticas IVA.pdf");
	}

	@Test
	void normalizaANfc() {
		String decomposed = Normalizer.normalize("Políticas.pdf", Normalizer.Form.NFD);

		assertThat(DocumentFilename.sanitize(decomposed).value()).isEqualTo("Políticas.pdf");
	}

	@Test
	void quitaCarpetasYTraversal() {
		assertThat(DocumentFilename.sanitize("../../etc/factura.pdf").value()).isEqualTo("factura.pdf");
		assertThat(DocumentFilename.sanitize("..\\..\\windows\\factura.pdf").value()).isEqualTo("factura.pdf");
		assertThat(DocumentFilename.sanitize("..factura.pdf").value()).isEqualTo("factura.pdf");
	}

	@Test
	void quitaCaracteresDeControlYReservados() {
		assertThat(DocumentFilename.sanitize("fac\u0000tu<ra>?.pdf").value()).isEqualTo("factura.pdf");
	}

	@Test
	void recortaA255ConservandoLaExtension() {
		DocumentFilename name = DocumentFilename.sanitize("x".repeat(300) + ".docx");

		assertThat(name.value()).hasSize(255).endsWith(".docx");
	}

	@Test
	void nombreVacioOSoloPuntos_noSeReconoce() {
		assertThatThrownBy(() -> DocumentFilename.sanitize("")).isInstanceOf(UnsupportedFileTypeException.class);
		assertThatThrownBy(() -> DocumentFilename.sanitize(null)).isInstanceOf(UnsupportedFileTypeException.class);
		assertThatThrownBy(() -> DocumentFilename.sanitize("../..")).isInstanceOf(UnsupportedFileTypeException.class);
	}

	@Test
	void extensionEnMinusculas() {
		assertThat(DocumentFilename.sanitize("Reporte.PDF").extension()).isEqualTo("pdf");
		assertThat(DocumentFilename.sanitize("sin-extension").extension()).isEmpty();
	}

	@Test
	void constructor_rechazaSeparadores() {
		assertThatThrownBy(() -> new DocumentFilename("a/b.pdf")).isInstanceOf(IllegalArgumentException.class);
	}
}

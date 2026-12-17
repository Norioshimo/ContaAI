package xyz.orioportfolio.contaai.modules.documents.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextCleanerTest {

	private final TextCleaner cleaner = new TextCleaner();

	@Test
	void normalizaANfc() {
		String decomposed = "Contribucio\u0301n"; // "ó" como o + acento combinante

		assertThat(cleaner.clean(decomposed)).isEqualTo("Contribución").hasSize(12);
	}

	@Test
	void eliminaCaracteresDeControlEInvisibles() {
		assertThat(cleaner.clean("Fac\u0000tu\u0007ra\u200B elec\u00ADtrónica\uFEFF")).isEqualTo("Factura electrónica");
	}

	@Test
	void uneLasPalabrasCortadasConGuionAlFinalDeLinea() {
		assertThat(cleaner.clean("La deprecia-\nción acumu-  \n  lada")).isEqualTo("La depreciación acumulada");
	}

	@Test
	void noUneGuionesQueNoEstanAlFinalDeLinea() {
		assertThat(cleaner.clean("Norte-Sur y 2024-2025")).isEqualTo("Norte-Sur y 2024-2025");
	}

	@Test
	void colapsaEspaciosYTabulaciones() {
		assertThat(cleaner.clean("  Activo \t\t corriente\u00A0\u00A0 total  ")).isEqualTo("Activo corriente total");
	}

	@Test
	void conservaLosParrafosYUneLasLineasDeUnParrafo() {
		String text = "Primer párrafo\ncontinúa aquí.\r\n\r\n\r\n  Segundo párrafo.\n \n\nTercero.";

		assertThat(cleaner.clean(text)).isEqualTo("Primer párrafo continúa aquí.\n\nSegundo párrafo.\n\nTercero.");
	}

	@Test
	void textoVacioONulo_devuelveVacio() {
		assertThat(cleaner.clean(null)).isEmpty();
		assertThat(cleaner.clean(" \n\n \t ")).isEmpty();
	}
}

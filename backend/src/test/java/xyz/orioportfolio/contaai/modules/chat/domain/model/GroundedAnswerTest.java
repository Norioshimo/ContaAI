package xyz.orioportfolio.contaai.modules.chat.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class GroundedAnswerTest {

	private final List<ContextFragment> fragments = List.of(fragment("uno"), fragment("dos"), fragment("tres"));

	@Test
	void noContext_devuelveElTextoFijoSinFuentes() {
		GroundedAnswer answer = GroundedAnswer.noContext();

		assertThat(answer.text()).isEqualTo(GroundedAnswer.NO_CONTEXT_TEXT);
		assertThat(answer.grounded()).isFalse();
		assertThat(answer.citations()).isEmpty();
	}

	@Test
	void elCentinelaSeTraduceASinContexto() {
		assertThat(GroundedAnswer.fromModel("  SIN_CONTEXTO\n", fragments)).isEqualTo(GroundedAnswer.noContext());
		assertThat(GroundedAnswer.fromModel("SIN_CONTEXTO.", fragments)).isEqualTo(GroundedAnswer.noContext());
	}

	@Test
	void lasFuentesSonLosFragmentosCitadosEnOrden() {
		GroundedAnswer answer = GroundedAnswer.fromModel("Vence el día 12 [3]. Se paga en línea [1][3].", fragments);

		assertThat(answer.grounded()).isTrue();
		assertThat(answer.citations()).extracting(Citation::ref).containsExactly(1, 3);
		assertThat(answer.citations()).extracting(c -> c.fragment().content()).containsExactly("uno", "tres");
	}

	@Test
	void aceptaCitasAgrupadas() {
		GroundedAnswer answer = GroundedAnswer.fromModel("Ambos lo dicen [1, 2].", fragments);

		assertThat(answer.text()).isEqualTo("Ambos lo dicen [1][2].");
		assertThat(answer.citations()).extracting(Citation::ref).containsExactly(1, 2);
	}

	@Test
	void quitaLasCitasFueraDeRango() {
		GroundedAnswer answer = GroundedAnswer.fromModel("Dato [2] y otro [9] o [0, 2, 99999999999].", fragments);

		assertThat(answer.text()).isEqualTo("Dato [2] y otro o [2].");
		assertThat(answer.citations()).extracting(Citation::ref).containsExactly(2);
	}

	@Test
	void sinCitasValidas_lasFuentesSonTodosLosFragmentos() {
		assertThat(GroundedAnswer.fromModel("Respuesta sin citar.", fragments).citations())
				.extracting(Citation::ref).containsExactly(1, 2, 3);
		assertThat(GroundedAnswer.fromModel("Inventada [7].", fragments).citations())
				.extracting(Citation::ref).containsExactly(1, 2, 3);
	}

	@Test
	void elExtractoSonLosPrimeros300Caracteres() {
		assertThat(new Citation(1, fragment("a".repeat(500))).excerpt()).isEqualTo("a".repeat(300));
		assertThat(new Citation(1, fragment("corto")).excerpt()).isEqualTo("corto");
		assertThat(new Citation(1, fragment("a".repeat(299) + "😀")).excerpt()).isEqualTo("a".repeat(299));
	}

	private static ContextFragment fragment(String content) {
		return new ContextFragment(UUID.randomUUID(), UUID.randomUUID(), "a.pdf", 1, content, 0.8);
	}
}

package xyz.orioportfolio.contaai.modules.chat.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class ConversationTest {

	private static final Instant CREATED = Instant.parse("2026-01-01T10:00:00Z");
	private static final Instant LATER = CREATED.plusSeconds(60);

	@Test
	void start_noTieneTituloNiMensajes() {
		Conversation conversation = start();

		assertThat(conversation.title()).isNull();
		assertThat(conversation.messages()).isEmpty();
		assertThat(conversation.updatedAt()).isEqualTo(CREATED);
	}

	@Test
	void addExchange_agregaPreguntaYRespuestaEnOrdenYActualizaUpdatedAt() {
		Conversation conversation = start();

		ask(conversation, "¿IVA?");

		assertThat(conversation.messages()).extracting(Message::role)
				.containsExactly(MessageRole.USER, MessageRole.ASSISTANT);
		assertThat(conversation.messages().get(0).grounded()).isNull();
		assertThat(conversation.messages().get(1).createdAt()).isAfter(conversation.messages().get(0).createdAt());
		assertThat(conversation.updatedAt()).isEqualTo(LATER);
		assertThat(conversation.createdAt()).isEqualTo(CREATED);
	}

	@Test
	void preguntaCorta_esElTituloCompleto() {
		Conversation conversation = start();

		ask(conversation, "  ¿Cuándo vence\n el IVA?  ");

		assertThat(conversation.title()).isEqualTo("¿Cuándo vence el IVA?");
	}

	@Test
	void preguntaLarga_seCortaEnUnEspacio() {
		Conversation conversation = start();

		ask(conversation, "palabra ".repeat(20));

		assertThat(conversation.title()).isEqualTo("palabra ".repeat(7).strip() + "…");
	}

	@Test
	void palabraDeMasDe60Caracteres_seCortaEn60() {
		Conversation conversation = start();

		ask(conversation, "a".repeat(80));

		assertThat(conversation.title()).isEqualTo("a".repeat(60) + "…");
	}

	@Test
	void segundaPregunta_noCambiaElTitulo() {
		Conversation conversation = start();

		ask(conversation, "Primera");
		ask(conversation, "Segunda");

		assertThat(conversation.title()).isEqualTo("Primera");
		assertThat(conversation.messages()).hasSize(4);
	}

	@Test
	void rename_cambiaElTituloSinTocarUpdatedAt() {
		Conversation conversation = start();

		conversation.rename("  Impuestos  ");

		assertThat(conversation.title()).isEqualTo("Impuestos");
		assertThat(conversation.updatedAt()).isEqualTo(CREATED);
		assertThatIllegalArgumentException().isThrownBy(() -> conversation.rename("  "));
		assertThatIllegalArgumentException().isThrownBy(() -> conversation.rename("a".repeat(121)));
	}

	private static Conversation start() {
		return Conversation.start(UUID.randomUUID(), UUID.randomUUID(), CREATED);
	}

	private static void ask(Conversation conversation, String question) {
		conversation.addExchange(question, "Respuesta", true, List.of(), LATER, LATER);
	}
}

package xyz.orioportfolio.contaai.modules.chat.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Conversación de un usuario con el asistente. Es la raíz del agregado: los mensajes y sus fuentes solo se agregan
 * a través de {@link #addExchange}.
 */
public class Conversation {

	public static final int MAX_TITLE_LENGTH = 120;
	/** Caracteres de la primera pregunta que forman el título automático. */
	public static final int AUTO_TITLE_LENGTH = 60;

	private final UUID id;
	private final UUID companyId;
	private final UUID userId;
	private String title;
	private final Instant createdAt;
	private Instant updatedAt;
	private final List<Message> messages;

	private Conversation(UUID id, UUID companyId, UUID userId, String title, Instant createdAt, Instant updatedAt,
			List<Message> messages) {
		this.id = Objects.requireNonNull(id, "id");
		this.companyId = Objects.requireNonNull(companyId, "companyId");
		this.userId = Objects.requireNonNull(userId, "userId");
		this.title = title;
		this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
		this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
		this.messages = new ArrayList<>(messages);
	}

	/** Conversación nueva: sin título ni mensajes. */
	public static Conversation start(UUID companyId, UUID userId, Instant now) {
		return new Conversation(UUID.randomUUID(), companyId, userId, null, now, now, List.of());
	}

	/** Reconstruye una conversación ya persistida. */
	public static Conversation restore(UUID id, UUID companyId, UUID userId, String title, Instant createdAt,
			Instant updatedAt, List<Message> messages) {
		return new Conversation(id, companyId, userId, title, createdAt, updatedAt, messages);
	}

	/** Cambia el título. No toca {@code updatedAt}, que ordena el listado por el último mensaje. */
	public void rename(String newTitle) {
		String stripped = newTitle == null ? "" : newTitle.strip();
		if (stripped.isEmpty() || stripped.length() > MAX_TITLE_LENGTH) {
			throw new IllegalArgumentException(
					"El título debe tener entre 1 y " + MAX_TITLE_LENGTH + " caracteres.");
		}
		title = stripped;
	}

	/**
	 * Agrega la pregunta y su respuesta, cada una con su hora, y devuelve el mensaje del asistente. La respuesta queda
	 * al menos un microsegundo después de la pregunta para que el orden cronológico sea único.
	 */
	public Message addExchange(String question, String answer, boolean grounded, List<MessageSource> sources,
			Instant askedAt, Instant answeredAt) {
		Instant repliedAt = answeredAt.isAfter(askedAt) ? answeredAt : askedAt.plus(1, ChronoUnit.MICROS);
		Message reply = Message.answer(answer, grounded, sources, repliedAt);
		messages.add(Message.question(question, askedAt));
		messages.add(reply);
		updatedAt = answeredAt;
		if (title == null) {
			title = titleFrom(question);
		}
		return reply;
	}

	/** Primeros {@value #AUTO_TITLE_LENGTH} caracteres, cortados en un espacio y con "…" si se recortó. */
	private static String titleFrom(String question) {
		String text = question.strip().replaceAll("\\s+", " ");
		if (text.length() <= AUTO_TITLE_LENGTH) {
			return text;
		}
		int cut = text.lastIndexOf(' ', AUTO_TITLE_LENGTH);
		if (cut <= 0) {
			// Una sola palabra muy larga: se corta sin partir un par sustituto (emoji).
			cut = Character.isHighSurrogate(text.charAt(AUTO_TITLE_LENGTH - 1)) ? AUTO_TITLE_LENGTH - 1
					: AUTO_TITLE_LENGTH;
		}
		return text.substring(0, cut) + "…";
	}

	public UUID id() {
		return id;
	}

	public UUID companyId() {
		return companyId;
	}

	public UUID userId() {
		return userId;
	}

	public String title() {
		return title;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}

	public List<Message> messages() {
		return List.copyOf(messages);
	}
}

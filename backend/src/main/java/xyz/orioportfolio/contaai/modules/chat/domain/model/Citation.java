package xyz.orioportfolio.contaai.modules.chat.domain.model;

/** Fuente de una respuesta: {@code ref} es el número {@code [n]} con el que se la cita. */
public record Citation(int ref, ContextFragment fragment) {

	static final int EXCERPT_LENGTH = 300;

	/** Primeros {@value #EXCERPT_LENGTH} caracteres del fragmento, sin partir un par sustituto. */
	public String excerpt() {
		String content = fragment.content();
		if (content.length() <= EXCERPT_LENGTH) {
			return content;
		}
		int end = Character.isHighSurrogate(content.charAt(EXCERPT_LENGTH - 1)) ? EXCERPT_LENGTH - 1 : EXCERPT_LENGTH;
		return content.substring(0, end);
	}
}

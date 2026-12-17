package xyz.orioportfolio.contaai.modules.chat.domain.model;

import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

/**
 * Respuesta del asistente y las fuentes que la respaldan. {@code grounded} es false cuando no hay contexto
 * suficiente en los documentos.
 */
public record GroundedAnswer(String text, boolean grounded, List<Citation> citations) {

	public static final String NO_CONTEXT_TEXT =
			"No encontré información suficiente en los documentos de la empresa para responder esta pregunta.";

	/** Lo que el modelo contesta cuando el contexto no alcanza (ver prompts/rag-system.st). */
	static final String NO_CONTEXT_SENTINEL = "SIN_CONTEXTO";

	/** {@code [1]} o {@code [1, 2]}, con el espacio anterior para poder quitar la marca entera. */
	private static final Pattern CITATION = Pattern.compile("([ \\t]*)\\[(\\d+(?:\\s*,\\s*\\d+)*)]");

	public static GroundedAnswer noContext() {
		return new GroundedAnswer(NO_CONTEXT_TEXT, false, List.of());
	}

	/**
	 * Interpreta el texto crudo del modelo. {@code fragments} es el contexto que recibió, en el orden en que se
	 * numeró desde 1. Las citas fuera de rango se quitan del texto; si no queda ninguna, las fuentes son todos los
	 * fragmentos.
	 */
	public static GroundedAnswer fromModel(String rawText, List<ContextFragment> fragments) {
		if (rawText.contains(NO_CONTEXT_SENTINEL)) {
			return noContext();
		}
		SortedSet<Integer> refs = new TreeSet<>();
		Matcher matcher = CITATION.matcher(rawText);
		StringBuilder text = new StringBuilder();
		while (matcher.find()) {
			StringBuilder valid = new StringBuilder();
			for (String number : matcher.group(2).split(",")) {
				int ref = parse(number.strip());
				if (ref >= 1 && ref <= fragments.size()) {
					refs.add(ref);
					valid.append('[').append(ref).append(']');
				}
			}
			String replacement = valid.isEmpty() ? "" : matcher.group(1) + valid;
			matcher.appendReplacement(text, Matcher.quoteReplacement(replacement));
		}
		matcher.appendTail(text);
		if (refs.isEmpty()) {
			IntStream.rangeClosed(1, fragments.size()).forEach(refs::add);
		}
		List<Citation> citations = refs.stream().map(ref -> new Citation(ref, fragments.get(ref - 1))).toList();
		return new GroundedAnswer(text.toString().strip(), true, citations);
	}

	/** 0 (fuera de rango) si el número no entra en un int. */
	private static int parse(String number) {
		return number.length() > 9 ? 0 : Integer.parseInt(number);
	}
}

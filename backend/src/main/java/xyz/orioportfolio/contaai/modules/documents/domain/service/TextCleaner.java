package xyz.orioportfolio.contaai.modules.documents.domain.service;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Limpia el texto extraído antes de dividirlo: normaliza Unicode (NFC), elimina caracteres de control e
 * invisibles, une las palabras cortadas con guion al final de una línea y colapsa los espacios. Los párrafos
 * (separados por una o más líneas en blanco) quedan separados por exactamente una línea en blanco; los saltos de
 * línea dentro de un párrafo (cortes de línea del PDF) pasan a ser espacios.
 */
public final class TextCleaner {

	private static final Pattern LINE_BREAKS = Pattern.compile("\\r\\n?|[\\u2028\\u2029\\u000B\\u000C\\u0085]");
	/** Controles (salvo salto de línea y tabulación), formato invisible (soft hyphen, zero-width, BOM). */
	private static final Pattern INVISIBLE = Pattern.compile("[\\p{Cc}&&[^\\n\\t]]|[\\u00AD\\u200B-\\u200D\\u2060\\uFEFF]");
	private static final Pattern HORIZONTAL_SPACES = Pattern.compile("[\\t\\x20\\u00A0\\u1680\\u2000-\\u200A\\u202F\\u205F\\u3000]+");
	private static final Pattern HYPHENATED_LINE_END = Pattern.compile("(\\p{L})-[ ]*\\n[ ]*(\\p{L})");
	private static final Pattern PARAGRAPH_BREAK = Pattern.compile("\\n[ ]*\\n[\\n ]*");
	private static final Pattern LINE_BREAK = Pattern.compile("[ ]*\\n[ ]*");

	public String clean(String text) {
		if (text == null || text.isEmpty()) {
			return "";
		}
		String result = Normalizer.normalize(text, Normalizer.Form.NFC);
		result = LINE_BREAKS.matcher(result).replaceAll("\n");
		result = INVISIBLE.matcher(result).replaceAll("");
		result = HORIZONTAL_SPACES.matcher(result).replaceAll(" ");
		result = HYPHENATED_LINE_END.matcher(result).replaceAll("$1$2");
		return Arrays.stream(PARAGRAPH_BREAK.split(result))
				.map(paragraph -> LINE_BREAK.matcher(paragraph).replaceAll(" ").strip())
				.filter(paragraph -> !paragraph.isEmpty())
				.collect(Collectors.joining("\n\n"));
	}
}

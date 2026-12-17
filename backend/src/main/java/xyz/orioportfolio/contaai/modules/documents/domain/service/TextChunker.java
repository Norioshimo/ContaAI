package xyz.orioportfolio.contaai.modules.documents.domain.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import xyz.orioportfolio.contaai.modules.documents.domain.model.ExtractedPage;
import xyz.orioportfolio.contaai.modules.documents.domain.port.TokenCounter;

/**
 * Divide el texto limpio en chunks de hasta {@code chunkSize} tokens, por párrafos, sin cruzar páginas.
 * <ul>
 * <li>Acumula párrafos hasta el tamaño. Un párrafo más largo que el tamaño se corta por oraciones (y una oración
 * demasiado larga, por palabras), así ningún chunk lo supera.</li>
 * <li>Cada chunk de una página, salvo el primero, empieza con el final del anterior: las últimas palabras que
 * entran en {@code overlapTokens}.</li>
 * </ul>
 */
public final class TextChunker {

	private static final Pattern PARAGRAPHS = Pattern.compile("\\n\\s*\\n");
	private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?…;:])\\s+");
	private static final Pattern WHITESPACE = Pattern.compile("\\s+");
	private static final String PARAGRAPH_SEPARATOR = "\n\n";

	/** Chunk listo para generar su embedding. {@code pageNumber} es null si la página no tiene número. */
	public record Chunk(Integer pageNumber, String content, int tokenCount) {
	}

	/** Fragmento indivisible al acumular: un párrafo, o una oración o grupo de palabras de un párrafo largo. */
	private record Unit(String text, boolean startsParagraph) {
	}

	private final TokenCounter tokenCounter;
	private final int chunkSize;
	private final int overlapTokens;

	public TextChunker(TokenCounter tokenCounter, int chunkSize, int overlapTokens) {
		this.tokenCounter = Objects.requireNonNull(tokenCounter, "tokenCounter");
		if (chunkSize < 1) {
			throw new IllegalArgumentException("El tamaño del chunk debe ser mayor que 0.");
		}
		if (overlapTokens < 0 || overlapTokens >= chunkSize) {
			throw new IllegalArgumentException("El overlap debe estar entre 0 y el tamaño del chunk.");
		}
		this.chunkSize = chunkSize;
		this.overlapTokens = overlapTokens;
	}

	/** Chunks de todas las páginas, en orden. Las páginas sin texto no generan chunks. */
	public List<Chunk> split(List<ExtractedPage> pages) {
		List<Chunk> chunks = new ArrayList<>();
		for (ExtractedPage page : pages) {
			chunks.addAll(splitPage(page));
		}
		return chunks;
	}

	private List<Chunk> splitPage(ExtractedPage page) {
		List<Chunk> chunks = new ArrayList<>();
		String current = "";
		boolean currentHasNewText = false;
		for (Unit unit : units(page.text())) {
			String candidate = join(current, unit);
			if (current.isEmpty() || tokenCounter.count(candidate) <= chunkSize) {
				current = candidate;
				currentHasNewText = true;
				continue;
			}
			chunks.add(chunk(page, current));
			current = join(overlapTail(current, unit), unit);
			currentHasNewText = true;
		}
		if (currentHasNewText && !current.isBlank()) {
			chunks.add(chunk(page, current));
		}
		return chunks;
	}

	/**
	 * Las últimas palabras de {@code previous} que entran en el overlap y que, sumadas a la siguiente unidad,
	 * no superan el tamaño del chunk.
	 */
	private String overlapTail(String previous, Unit next) {
		if (overlapTokens == 0) {
			return "";
		}
		String[] words = WHITESPACE.split(previous.strip());
		String tail = "";
		for (int i = words.length - 1; i >= 0; i--) {
			String candidate = words[i] + (tail.isEmpty() ? "" : " " + tail);
			if (tokenCounter.count(candidate) > overlapTokens
					|| tokenCounter.count(join(candidate, next)) > chunkSize) {
				break;
			}
			tail = candidate;
		}
		return tail;
	}

	private List<Unit> units(String text) {
		List<Unit> units = new ArrayList<>();
		for (String paragraph : PARAGRAPHS.split(text)) {
			String trimmed = paragraph.strip();
			if (trimmed.isEmpty()) {
				continue;
			}
			if (tokenCounter.count(trimmed) <= chunkSize) {
				units.add(new Unit(trimmed, true));
				continue;
			}
			List<String> pieces = fitPieces(Arrays.asList(SENTENCE_END.split(trimmed)), " ");
			for (int i = 0; i < pieces.size(); i++) {
				units.add(new Unit(pieces.get(i), i == 0));
			}
		}
		return units;
	}

	/**
	 * Agrupa las partes (oraciones) en piezas de hasta {@code chunkSize} tokens. Una parte que sola supera el
	 * tamaño se corta por palabras.
	 */
	private List<String> fitPieces(List<String> parts, String separator) {
		List<String> pieces = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		for (String part : parts) {
			String trimmed = part.strip();
			if (trimmed.isEmpty()) {
				continue;
			}
			if (tokenCounter.count(trimmed) > chunkSize) {
				if (!current.isEmpty()) {
					pieces.add(current.toString());
					current.setLength(0);
				}
				pieces.addAll(splitByWords(trimmed));
				continue;
			}
			String candidate = current.isEmpty() ? trimmed : current + separator + trimmed;
			if (tokenCounter.count(candidate) <= chunkSize) {
				current.setLength(0);
				current.append(candidate);
			}
			else {
				pieces.add(current.toString());
				current.setLength(0);
				current.append(trimmed);
			}
		}
		if (!current.isEmpty()) {
			pieces.add(current.toString());
		}
		return pieces;
	}

	private List<String> splitByWords(String text) {
		List<String> pieces = new ArrayList<>();
		String current = "";
		for (String word : WHITESPACE.split(text)) {
			if (tokenCounter.count(word) > chunkSize) {
				if (!current.isEmpty()) {
					pieces.add(current);
					current = "";
				}
				pieces.addAll(splitByCharacters(word));
				continue;
			}
			String candidate = current.isEmpty() ? word : current + " " + word;
			if (tokenCounter.count(candidate) <= chunkSize) {
				current = candidate;
			}
			else {
				pieces.add(current);
				current = word;
			}
		}
		if (!current.isEmpty()) {
			pieces.add(current);
		}
		return pieces;
	}

	/** Último recurso para una "palabra" enorme (p. ej. una tira de símbolos): cortes que entren en el tamaño. */
	private List<String> splitByCharacters(String word) {
		List<String> pieces = new ArrayList<>();
		int start = 0;
		while (start < word.length()) {
			int end = word.length();
			while (end > start + 1 && tokenCounter.count(word.substring(start, end)) > chunkSize) {
				end = start + Math.max(1, (end - start) / 2);
			}
			pieces.add(word.substring(start, end));
			start = end;
		}
		return pieces;
	}

	private static String join(String current, Unit unit) {
		if (current.isEmpty()) {
			return unit.text();
		}
		return current + (unit.startsParagraph() ? PARAGRAPH_SEPARATOR : " ") + unit.text();
	}

	private Chunk chunk(ExtractedPage page, String content) {
		return new Chunk(page.pageNumber(), content, tokenCounter.count(content));
	}
}

package xyz.orioportfolio.contaai.modules.documents.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import xyz.orioportfolio.contaai.modules.documents.domain.model.ExtractedPage;
import xyz.orioportfolio.contaai.modules.documents.domain.port.TokenCounter;
import xyz.orioportfolio.contaai.modules.documents.domain.service.TextChunker.Chunk;

class TextChunkerTest {

	/** Un token por palabra: hace los tamaños fáciles de razonar. */
	private static final TokenCounter WORDS = text -> text.isBlank() ? 0 : text.strip().split("\\s+").length;

	@Test
	void parrafosQueEntran_vanEnUnSoloChunk() {
		TextChunker chunker = new TextChunker(WORDS, 10, 2);

		List<Chunk> chunks = chunker.split(List.of(new ExtractedPage(1, "uno dos tres\n\ncuatro cinco")));

		assertThat(chunks).singleElement().satisfies(chunk -> {
			assertThat(chunk.content()).isEqualTo("uno dos tres\n\ncuatro cinco");
			assertThat(chunk.pageNumber()).isEqualTo(1);
			assertThat(chunk.tokenCount()).isEqualTo(5);
		});
	}

	@Test
	void acumulaParrafosHastaElTamanoYSolapaConElAnterior() {
		TextChunker chunker = new TextChunker(WORDS, 6, 2);
		String text = "a1 a2 a3 a4\n\nb1 b2 b3 b4\n\nc1 c2";

		List<Chunk> chunks = chunker.split(List.of(new ExtractedPage(1, text)));

		assertThat(chunks).extracting(Chunk::content)
				.containsExactly("a1 a2 a3 a4", "a3 a4\n\nb1 b2 b3 b4", "b3 b4\n\nc1 c2");
		assertConsecutiveChunksOverlap(chunks);
	}

	@Test
	void ningunChunkSuperaElTamano() {
		TextChunker chunker = new TextChunker(WORDS, 20, 5);
		String text = IntStream.range(0, 30)
				.mapToObj(p -> IntStream.range(0, 3 + p % 9).mapToObj(w -> "p" + p + "w" + w).collect(Collectors.joining(" ")) + ".")
				.collect(Collectors.joining("\n\n"));

		List<Chunk> chunks = chunker.split(List.of(new ExtractedPage(1, text)));

		assertThat(chunks).hasSizeGreaterThan(5)
				.allSatisfy(chunk -> assertThat(WORDS.count(chunk.content())).isLessThanOrEqualTo(20));
		assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.tokenCount()).isEqualTo(WORDS.count(chunk.content())));
		assertConsecutiveChunksOverlap(chunks);
	}

	@Test
	void parrafoMasLargoQueElTamano_seCortaPorOraciones() {
		TextChunker chunker = new TextChunker(WORDS, 5, 0);
		String paragraph = "Uno dos tres. Cuatro cinco seis. Siete ocho.";

		List<Chunk> chunks = chunker.split(List.of(new ExtractedPage(2, paragraph)));

		assertThat(chunks).extracting(Chunk::content)
				.containsExactly("Uno dos tres.", "Cuatro cinco seis. Siete ocho.");
		assertThat(chunks).extracting(Chunk::pageNumber).containsOnly(2);
	}

	@Test
	void oracionMasLargaQueElTamano_seCortaPorPalabras() {
		TextChunker chunker = new TextChunker(WORDS, 4, 0);

		List<Chunk> chunks = chunker.split(List.of(new ExtractedPage(null, "a b c d e f g h i j")));

		assertThat(chunks).extracting(Chunk::content).containsExactly("a b c d", "e f g h", "i j");
		assertThat(chunks).extracting(Chunk::pageNumber).containsOnlyNulls();
	}

	@Test
	void losChunksNoCruzanPaginas() {
		TextChunker chunker = new TextChunker(WORDS, 100, 10);

		List<Chunk> chunks = chunker.split(List.of(new ExtractedPage(1, "fin de la uno"),
				new ExtractedPage(2, ""), new ExtractedPage(3, "inicio de la tres")));

		assertThat(chunks).extracting(Chunk::pageNumber).containsExactly(1, 3);
		assertThat(chunks).extracting(Chunk::content).containsExactly("fin de la uno", "inicio de la tres");
	}

	@Test
	void sinTexto_noHayChunks() {
		TextChunker chunker = new TextChunker(WORDS, 10, 2);

		assertThat(chunker.split(List.of(new ExtractedPage(1, " "), new ExtractedPage(null, "")))).isEmpty();
	}

	@Test
	void validaTamanoYOverlap() {
		assertThatThrownBy(() -> new TextChunker(WORDS, 0, 0)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new TextChunker(WORDS, 10, 10)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new TextChunker(WORDS, 10, -1)).isInstanceOf(IllegalArgumentException.class);
	}

	/** El chunk siguiente de la misma página empieza con las últimas palabras del anterior. */
	private static void assertConsecutiveChunksOverlap(List<Chunk> chunks) {
		for (int i = 1; i < chunks.size(); i++) {
			Chunk previous = chunks.get(i - 1);
			Chunk next = chunks.get(i);
			if (Objects.equals(previous.pageNumber(), next.pageNumber())) {
				assertThat(sharedWords(previous.content(), next.content())).as("solapamiento del chunk %d", i)
						.isPositive();
			}
		}
	}

	/** Largo del prefijo más largo de {@code next} que coincide con un sufijo de {@code previous}, en palabras. */
	private static int sharedWords(String previous, String next) {
		List<String> nextWords = List.of(next.strip().split("\\s+"));
		List<String> prevWords = List.of(previous.strip().split("\\s+"));
		for (int len = Math.min(nextWords.size(), prevWords.size()); len > 0; len--) {
			if (nextWords.subList(0, len).equals(prevWords.subList(prevWords.size() - len, prevWords.size()))) {
				return len;
			}
		}
		return 0;
	}
}

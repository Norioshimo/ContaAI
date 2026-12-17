package xyz.orioportfolio.contaai.modules.documents.infrastructure.extraction;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;

import org.apache.commons.io.input.CloseShieldInputStream;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.HttpHeaders;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.parser.ocr.TesseractOCRConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import xyz.orioportfolio.contaai.modules.documents.domain.model.ExtractedPage;
import xyz.orioportfolio.contaai.modules.documents.domain.model.FileType;
import xyz.orioportfolio.contaai.modules.documents.domain.port.TextExtractor;

/**
 * Extrae el texto con Tika. Tika entrega el documento como XHTML: en PDF cada página es un
 * {@code <div class="page">}, y de ahí sale el número de página. DOCX y TXT devuelven una sola entrada sin número.
 * Cada bloque (párrafo, título, fila...) termina con una línea en blanco. Sin OCR: un PDF escaneado no da texto.
 */
@Component
public class TikaTextExtractor implements TextExtractor {

	private static final Logger log = LoggerFactory.getLogger(TikaTextExtractor.class);

	private final Parser parser = new AutoDetectParser();

	@Override
	public List<ExtractedPage> extract(InputStream content, FileType type) {
		Metadata metadata = new Metadata();
		metadata.set(HttpHeaders.CONTENT_TYPE, type.mimeType());
		PageCollector collector = new PageCollector();
		try {
			parser.parse(CloseShieldInputStream.wrap(content), collector, metadata, parseContext());
		}
		catch (IOException ex) {
			throw new UncheckedIOException("No se pudo leer el archivo.", ex);
		}
		catch (TikaException | SAXException ex) {
			throw new IllegalStateException("No se pudo extraer el texto del archivo: " + ex.getMessage(), ex);
		}
		List<ExtractedPage> pages = collector.pages();
		if (type == FileType.PDF && !collector.foundPageMarks()) {
			log.warn("Tika no separó las páginas del PDF: se procesa todo el texto sin número de página");
		}
		return pages;
	}

	private static ParseContext parseContext() {
		TesseractOCRConfig ocr = new TesseractOCRConfig();
		ocr.setSkipOcr(true);
		ParseContext context = new ParseContext();
		context.set(TesseractOCRConfig.class, ocr);
		return context;
	}

	/**
	 * Junta el texto del XHTML de Tika. Con marcas de página, cada {@code <div class="page">} es una entrada
	 * numerada desde 1 (el texto fuera de una página se descarta); sin marcas, todo va en una entrada sin número.
	 */
	static final class PageCollector extends DefaultHandler {

		private static final Set<String> BLOCKS = Set.of("p", "div", "h1", "h2", "h3", "h4", "h5", "h6", "li",
				"tr", "table", "blockquote", "pre", "section");

		private final List<ExtractedPage> pages = new ArrayList<>();
		/** Por cada div abierto, si es una página. */
		private final Deque<Boolean> openDivs = new ArrayDeque<>();
		private StringBuilder current = new StringBuilder();
		private int headDepth;

		@Override
		public void startElement(String uri, String localName, String qName, Attributes attributes) {
			String name = name(localName, qName);
			if ("head".equals(name)) {
				headDepth++;
			}
			else if ("div".equals(name)) {
				boolean page = "page".equals(attributes.getValue("class"));
				if (page) {
					current = new StringBuilder();
				}
				openDivs.push(page);
			}
		}

		@Override
		public void endElement(String uri, String localName, String qName) {
			String name = name(localName, qName);
			if ("head".equals(name)) {
				headDepth--;
				return;
			}
			if ("br".equals(name)) {
				current.append('\n');
			}
			if (BLOCKS.contains(name)) {
				current.append("\n\n");
			}
			if ("div".equals(name) && !openDivs.isEmpty() && openDivs.pop()) {
				pages.add(new ExtractedPage(pages.size() + 1, current.toString()));
				current = new StringBuilder();
			}
		}

		@Override
		public void characters(char[] ch, int start, int length) {
			if (headDepth == 0) {
				current.append(ch, start, length);
			}
		}

		@Override
		public void ignorableWhitespace(char[] ch, int start, int length) {
			characters(ch, start, length);
		}

		boolean foundPageMarks() {
			return !pages.isEmpty();
		}

		List<ExtractedPage> pages() {
			return pages.isEmpty() ? List.of(new ExtractedPage(null, current.toString())) : List.copyOf(pages);
		}

		private static String name(String localName, String qName) {
			return localName != null && !localName.isEmpty() ? localName : qName;
		}
	}
}

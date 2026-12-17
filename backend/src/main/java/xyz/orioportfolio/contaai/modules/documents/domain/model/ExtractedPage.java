package xyz.orioportfolio.contaai.modules.documents.domain.model;

/**
 * Texto extraído de una página. {@code pageNumber} empieza en 1 y es null cuando el formato no tiene páginas
 * (DOCX, TXT) o no se pudieron separar. Los párrafos van separados por una línea en blanco.
 */
public record ExtractedPage(Integer pageNumber, String text) {

	public ExtractedPage {
		if (pageNumber != null && pageNumber < 1) {
			throw new IllegalArgumentException("pageNumber empieza en 1.");
		}
		text = text == null ? "" : text;
	}
}

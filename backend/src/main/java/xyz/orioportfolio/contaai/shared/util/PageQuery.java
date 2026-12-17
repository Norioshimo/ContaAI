package xyz.orioportfolio.contaai.shared.util;

/**
 * Página pedida: número (desde 0) y tamaño. Java puro: la usan los puertos del dominio y los casos
 * de uso, que no pueden depender de {@code org.springframework.data.Pageable}.
 */
public record PageQuery(int page, int size) {

	public static final int DEFAULT_SIZE = 20;
	public static final int MAX_SIZE = 100;

	public PageQuery {
		if (page < 0) {
			throw new IllegalArgumentException("page no puede ser negativo.");
		}
		if (size < 1 || size > MAX_SIZE) {
			throw new IllegalArgumentException("size debe estar entre 1 y " + MAX_SIZE + ".");
		}
	}

	/** Normaliza los parámetros de la petición: valores nulos o fuera de rango toman el default o el límite. */
	public static PageQuery of(Integer page, Integer size) {
		int safePage = page == null || page < 0 ? 0 : page;
		int safeSize = size == null || size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
		return new PageQuery(safePage, safeSize);
	}

	public long offset() {
		return (long) page * size;
	}
}

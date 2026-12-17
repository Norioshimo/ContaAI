package xyz.orioportfolio.contaai.shared.util;

import java.util.List;
import java.util.function.Function;

/** Página de resultados. Java puro: la devuelven los puertos del dominio y los casos de uso. */
public record PageResult<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	public PageResult {
		content = List.copyOf(content);
	}

	public static <T> PageResult<T> of(List<T> content, PageQuery query, long totalElements) {
		int totalPages = (int) ((totalElements + query.size() - 1) / query.size());
		return new PageResult<>(content, query.page(), query.size(), totalElements, totalPages);
	}

	public <R> PageResult<R> map(Function<T, R> mapper) {
		return new PageResult<>(content.stream().map(mapper).toList(), page, size, totalElements, totalPages);
	}
}

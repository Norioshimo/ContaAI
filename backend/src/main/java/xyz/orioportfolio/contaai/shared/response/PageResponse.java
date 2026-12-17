package xyz.orioportfolio.contaai.shared.response;

import java.util.List;
import java.util.function.Function;

import xyz.orioportfolio.contaai.shared.util.PageResult;

/**
 * Formato estándar de página de la API:
 * {@code { content, page, size, totalElements, totalPages }}.
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	public static <R, T> PageResponse<T> from(PageResult<R> result, Function<R, T> mapper) {
		return new PageResponse<>(result.content().stream().map(mapper).toList(),
				result.page(), result.size(), result.totalElements(), result.totalPages());
	}
}

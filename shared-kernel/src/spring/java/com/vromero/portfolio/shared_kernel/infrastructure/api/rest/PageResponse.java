package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;

/**
 * A page of the results of a search, as answered by a REST API: its items, already assembled into
 * responses, the page number and size that were requested, the total number of items that meet the
 * filters and the number of pages they fill.
 *
 * @param <R> type of the responses of the items
 */
public record PageResponse<R>(List<R> items, int page, int size, long totalItems, long totalPages) {

	/**
	 * The response of a page, with every item converted by the given assembler, in the same order.
	 *
	 * @param assembler converts an item into its response, for example
	 * {@code OrderResponseAssembler::toResponse}
	 */
	public static <T, R> PageResponse<R> of(Page<T> page, Function<? super T, ? extends R> assembler) {
		Objects.requireNonNull(page, "page must not be null");
		Objects.requireNonNull(assembler, "assembler must not be null");
		List<R> items = page.items().stream().<R>map(assembler).toList();
		return new PageResponse<>(items, page.page(), page.size(), page.totalItems(),
				Math.ceilDiv(page.totalItems(), page.size()));
	}

}

package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.List;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;

/**
 * A page of the results of a search (ADR-0039): its items, its number and size, as requested by
 * the {@link Criteria}, and the total number of items that meet the filters.
 * <p>
 * Invariants: the items are mandatory and have no null elements; the page is not negative; the
 * size is between 1 and 100; and the total is not negative.
 *
 * @param <T> type of the items
 */
public final class Page<T> {

	private static final String ITEMS = "page.items";
	private static final String PAGE = "page.page";
	private static final String SIZE = "page.size";
	private static final String TOTAL_ITEMS = "page.totalItems";

	private final List<T> items;
	private final int page;
	private final int size;
	private final long totalItems;

	private Page(List<T> items, int page, int size, long totalItems) {
		this.items = Lists.require(ValueUtils.of(ITEMS, items));
		this.page = PageSize.requirePage(PAGE, page);
		this.size = PageSize.requireSize(SIZE, size);
		Numbers.requireNotNegative(ValueUtils.of(TOTAL_ITEMS, totalItems));
		this.totalItems = totalItems;
	}

	public static <T> Page<T> of(List<T> items, int page, int size, long totalItems) {
		return new Page<>(items, page, size, totalItems);
	}

	public List<T> items() {
		return items;
	}

	public int page() {
		return page;
	}

	public int size() {
		return size;
	}

	public long totalItems() {
		return totalItems;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof Page<?> that && items.equals(that.items) && page == that.page && size == that.size
				&& totalItems == that.totalItems;
	}

	@Override
	public int hashCode() {
		return Objects.hash(items, page, size, totalItems);
	}

	@Override
	public String toString() {
		return "page " + page + " of size " + size + ", " + totalItems + " items in total: " + items;
	}

}

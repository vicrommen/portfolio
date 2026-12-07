package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Page}. The expected messages are defined here once.
 */
public final class PageAssertions {

	private static final String ITEMS = "page.items";
	private static final String PAGE = "page.page";
	private static final String SIZE = "page.size";
	private static final String TOTAL_ITEMS = "page.totalItems";

	private PageAssertions() {
	}

	public static <T> void assertCreatedFrom(List<T> items, int page, int size, long totalItems, Page<T> actual) {
		assertThat(actual.items()).isEqualTo(items);
		assertThat(actual.page()).isEqualTo(page);
		assertThat(actual.size()).isEqualTo(size);
		assertThat(actual.totalItems()).isEqualTo(totalItems);
	}

	public static <T> void assertEquals(Page<T> expected, Page<T> actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertRejectedAsMissingItems(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(ITEMS, creation);
	}

	public static void assertRejectedAsNullItem(int index, ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsNullElement(ITEMS, index, creation);
	}

	public static void assertRejectedAsNegativePage(int page, ThrowingCallable creation) {
		CriteriaShapeAssertions.assertRejectedAsNegativePage(PAGE, page, creation);
	}

	public static void assertRejectedAsSizeOutOfRange(int size, ThrowingCallable creation) {
		CriteriaShapeAssertions.assertRejectedAsSizeOutOfRange(SIZE, size, creation);
	}

	public static void assertRejectedAsNegativeTotal(long totalItems, ThrowingCallable creation) {
		NumbersAssertions.assertRejectedAsNegative(TOTAL_ITEMS, totalItems, creation);
	}

}

package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Criteria}. The expected messages are defined here once.
 */
public final class CriteriaAssertions {

	private static final String FILTERS = "criteria.filters";
	private static final String SORTS = "criteria.sorts";
	private static final String PAGE = "criteria.page";
	private static final String SIZE = "criteria.size";

	private CriteriaAssertions() {
	}

	public static void assertCreatedFrom(List<Filter> filters, List<Sort> sorts, int page, int size,
			Criteria actual) {
		assertThat(actual.filters()).isEqualTo(filters);
		assertThat(actual.sorts()).isEqualTo(sorts);
		assertThat(actual.page()).isEqualTo(page);
		assertThat(actual.size()).isEqualTo(size);
	}

	public static void assertEquals(Criteria expected, Criteria actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertRejectedAsMissingFilters(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(FILTERS, creation);
	}

	public static void assertRejectedAsNullFilter(int index, ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsNullElement(FILTERS, index, creation);
	}

	public static void assertRejectedAsMissingSorts(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(SORTS, creation);
	}

	public static void assertRejectedAsNullSort(int index, ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsNullElement(SORTS, index, creation);
	}

	public static void assertRejectedAsNegativePage(int page, ThrowingCallable creation) {
		CriteriaShapeAssertions.assertRejectedAsNegativePage(PAGE, page, creation);
	}

	public static void assertRejectedAsSizeOutOfRange(int size, ThrowingCallable creation) {
		CriteriaShapeAssertions.assertRejectedAsSizeOutOfRange(SIZE, size, creation);
	}

}

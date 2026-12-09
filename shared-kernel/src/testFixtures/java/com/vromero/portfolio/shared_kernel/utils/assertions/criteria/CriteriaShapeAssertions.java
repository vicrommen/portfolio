package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.NegativePageException;
import com.vromero.portfolio.shared_kernel.domain.criteria.PageSizeOutOfRangeException;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Assertions for the page and size rules shared by {@code Criteria} and {@code Page}. The expected
 * messages are defined here once, matching their exceptions.
 */
final class CriteriaShapeAssertions {

	private CriteriaShapeAssertions() {
	}

	static void assertRejectedAsNegativePage(String name, int page, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(NegativePageException.class, NegativePageException.CODE, name,
				name + " must not be negative: " + page, creation);
	}

	static void assertRejectedAsSizeOutOfRange(String name, int size, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(PageSizeOutOfRangeException.class, PageSizeOutOfRangeException.CODE, name,
				name + " must be between 1 and 100, but was " + size, creation);
	}

}

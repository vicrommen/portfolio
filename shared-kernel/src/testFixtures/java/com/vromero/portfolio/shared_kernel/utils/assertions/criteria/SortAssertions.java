package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;
import com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Sort}. The expected messages are defined here once.
 */
public final class SortAssertions {

	private static final String FIELD = "criteria.sort.field";
	private static final String DIRECTION = "criteria.sort.direction";

	private SortAssertions() {
	}

	public static void assertCreatedFrom(String field, SortDirection direction, Sort actual) {
		assertThat(actual.field()).isEqualTo(field);
		assertThat(actual.direction()).isEqualTo(direction);
	}

	public static void assertEquals(Sort expected, Sort actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	/** A missing field is rejected as blank, like any text ({@code Text}). */
	public static void assertRejectedAsMissingField(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank(FIELD, creation);
	}

	public static void assertRejectedAsBlankField(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank(FIELD, creation);
	}

	public static void assertRejectedAsMissingDirection(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(DIRECTION, creation);
	}

}

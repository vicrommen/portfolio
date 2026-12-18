package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedFilter;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link ValidatedFilter}.
 */
public final class ValidatedFilterAssertions {

	private ValidatedFilterAssertions() {
	}

	/**
	 * Checks that the validated filter keeps the field and the operator of the filter, holds the
	 * converted values in the same order, and ignores case as its field declares.
	 */
	public static void assertValidatedFrom(Filter filter, List<?> values, boolean ignoringCase,
			ValidatedFilter actual) {
		assertThat(actual.field()).isEqualTo(filter.field());
		assertThat(actual.operator()).isEqualTo(filter.operator());
		assertThat(actual.values()).containsExactlyElementsOf(values);
		assertThat(actual.isIgnoringCase()).isEqualTo(ignoringCase);
	}

	public static void assertEquals(ValidatedFilter expected, ValidatedFilter actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

}

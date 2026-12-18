package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedFilter;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link ValidatedCriteria}.
 */
public final class ValidatedCriteriaAssertions {

	private ValidatedCriteriaAssertions() {
	}

	/**
	 * Checks that the validated criteria holds the given validated filters, and the sorts, page and
	 * size of the criteria it was validated from.
	 */
	public static void assertValidatedFrom(Criteria criteria, List<ValidatedFilter> filters,
			ValidatedCriteria actual) {
		assertThat(actual.filters()).isEqualTo(filters);
		assertThat(actual.sorts()).isEqualTo(criteria.sorts());
		assertThat(actual.page()).isEqualTo(criteria.page());
		assertThat(actual.size()).isEqualTo(criteria.size());
	}

	public static void assertEquals(ValidatedCriteria expected, ValidatedCriteria actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

}

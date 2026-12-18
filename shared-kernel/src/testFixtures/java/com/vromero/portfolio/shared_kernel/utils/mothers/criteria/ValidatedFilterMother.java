package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedFilter;

/**
 * Creates validated filters for tests. They can only be obtained by validating a {@link Criteria}
 * against a white list, so they are created that way, with the white list of
 * {@link SearchableFieldsMother}.
 */
public final class ValidatedFilterMother {

	private ValidatedFilterMother() {
	}

	/** {@link FilterMother#equalTo()}, accepted by the white list. */
	public static ValidatedFilter equalTo() {
		return validated(FilterMother.equalTo());
	}

	/** {@link FilterMother#between()}, accepted by the white list, with its values read as instants. */
	public static ValidatedFilter between() {
		return validated(FilterMother.between());
	}

	private static ValidatedFilter validated(Filter filter) {
		return Criteria.of(List.of(filter), List.of(), 0, CriteriaMother.size())
				.validate(SearchableFieldsMother.whiteList())
				.filters()
				.getFirst();
	}

}

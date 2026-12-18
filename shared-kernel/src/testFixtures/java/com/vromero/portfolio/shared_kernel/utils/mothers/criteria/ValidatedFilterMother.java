package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedFilter;

/**
 * Creates validated filters for tests. They can only be obtained by validating a {@link Criteria}
 * against a white list, so they are taken from the criteria of {@link ValidatedCriteriaMother}.
 */
public final class ValidatedFilterMother {

	private ValidatedFilterMother() {
	}

	/** {@link FilterMother#equalTo()}, accepted by the white list. */
	public static ValidatedFilter equalTo() {
		return ValidatedCriteriaMother.withFilters(FilterMother.equalTo()).filters().getFirst();
	}

	/** {@link FilterMother#between()}, accepted by the white list, with its values read as instants. */
	public static ValidatedFilter between() {
		return ValidatedCriteriaMother.withFilters(FilterMother.between()).filters().getFirst();
	}

}

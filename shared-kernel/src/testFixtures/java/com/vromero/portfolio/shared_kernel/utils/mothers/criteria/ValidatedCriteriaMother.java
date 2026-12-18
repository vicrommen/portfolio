package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

/**
 * Creates validated criteria for tests. They can only be obtained by validating a {@link Criteria}
 * against a white list, so they are created that way, with the white list of
 * {@link SearchableFieldsMother}.
 */
public final class ValidatedCriteriaMother {

	private ValidatedCriteriaMother() {
	}

	/** The first page of a search with a filter and a sort, accepted by the white list. */
	public static ValidatedCriteria firstPage() {
		return CriteriaMother.firstPage().validate(SearchableFieldsMother.whiteList());
	}

}

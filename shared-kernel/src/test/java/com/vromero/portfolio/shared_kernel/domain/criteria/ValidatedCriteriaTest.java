package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedCriteriaAssertions.assertEquals;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.ValidatedCriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.ValidatedFilterMother;

class ValidatedCriteriaTest {

	@Test
	void isEqualWhenItsPartsAreEqual() {
		// Given two criteria validated from the same criteria
		ValidatedCriteria criteria = ValidatedCriteriaMother.firstPage();
		ValidatedCriteria other = ValidatedCriteriaMother.firstPage();

		// When they are compared
		// Then they are equal
		assertEquals(criteria, other);
	}

	@Test
	void isNotEqualWhenItsPageDiffers() {
		// Given two validated criteria that only differ in their page
		ValidatedCriteria criteria = ValidatedCriteriaMother.firstPage();
		ValidatedCriteria other = new ValidatedCriteria(criteria.filters(), criteria.sorts(), 1, criteria.size());

		// When they are compared
		// Then they are not equal
		assertThat(criteria).isNotEqualTo(other);
	}

	@Test
	void keepsItsFiltersAndSortsWhenTheListsItWasCreatedWithChange() {
		// Given a validated criteria created with lists of filters and sorts
		List<ValidatedFilter> filters = new ArrayList<>(List.of(ValidatedFilterMother.equalTo()));
		List<Sort> sorts = new ArrayList<>(List.of(SortMother.newestFirst()));
		ValidatedCriteria criteria = new ValidatedCriteria(filters, sorts, 0, CriteriaMother.size());

		// When the lists change
		filters.add(ValidatedFilterMother.between());
		sorts.clear();

		// Then the criteria keeps its filters and sorts
		assertThat(criteria.filters()).containsExactly(ValidatedFilterMother.equalTo());
		assertThat(criteria.sorts()).containsExactly(SortMother.newestFirst());
	}

	@Test
	void doesNotLetItsFiltersOrSortsChange() {
		// Given a validated criteria
		ValidatedCriteria criteria = ValidatedCriteriaMother.firstPage();

		// When its filters or its sorts are changed
		// Then the change is refused
		assertThatExceptionOfType(UnsupportedOperationException.class)
				.isThrownBy(() -> criteria.filters().add(ValidatedFilterMother.between()));
		assertThatExceptionOfType(UnsupportedOperationException.class)
				.isThrownBy(() -> criteria.sorts().clear());
	}

}

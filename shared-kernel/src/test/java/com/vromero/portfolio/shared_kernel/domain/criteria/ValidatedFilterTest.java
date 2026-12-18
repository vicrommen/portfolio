package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedFilterAssertions.assertEquals;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.ValidatedFilterMother;

class ValidatedFilterTest {

	@Test
	void isEqualWhenItsPartsAreEqual() {
		// Given two filters validated from the same filter
		ValidatedFilter filter = ValidatedFilterMother.equalTo();
		ValidatedFilter other = ValidatedFilterMother.equalTo();

		// When they are compared
		// Then they are equal
		assertEquals(filter, other);
	}

	@Test
	void isNotEqualWhenItsPartsDiffer() {
		// Given two filters validated from different filters
		ValidatedFilter filter = ValidatedFilterMother.equalTo();
		ValidatedFilter other = ValidatedFilterMother.between();

		// When they are compared
		// Then they are not equal
		assertThat(filter).isNotEqualTo(other);
	}

	@Test
	void keepsItsValuesWhenTheListItWasCreatedWithChanges() {
		// Given a filter created with a list of values
		List<Object> values = new ArrayList<>(List.of(FilterMother.value()));
		ValidatedFilter filter = new ValidatedFilter(FilterMother.field(), FilterOperator.EQ, values, false);

		// When the list changes
		values.add(FilterMother.value());

		// Then the filter keeps its values
		assertThat(filter.values()).containsExactly(FilterMother.value());
	}

	@Test
	void doesNotLetItsValuesChange() {
		// Given a validated filter
		ValidatedFilter filter = ValidatedFilterMother.equalTo();

		// When its values are changed
		// Then the change is refused
		assertThatExceptionOfType(UnsupportedOperationException.class)
				.isThrownBy(() -> filter.values().add(FilterMother.value()));
	}

}

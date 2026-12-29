package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsWrongNumberOfValues;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedFilterAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedFilterAssertions.assertValidatedFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.ValidatedFilterMother;

class ValidatedFilterTest {

	@Test
	void createsFromTheValueOfAValueObject() {
		// Given a value object
		Version value = VersionMother.stored();

		// When a filter that compares a field with it is created
		ValidatedFilter filter = ValidatedFilter.of(FilterMother.field(), FilterOperator.EQ, value);

		// Then it holds the value of the value object, compared with case
		assertValidatedFrom(FilterMother.equalTo(), List.of(VersionMother.storedValue()), false, filter);
	}

	@Test
	void createsFromAConstantOfAnEnum() {
		// Given a constant of an enum
		SortDirection constant = SortDirection.DESC;

		// When a filter that compares a field with it is created
		ValidatedFilter filter = ValidatedFilter.of(FilterMother.directionEqualTo().field(), FilterOperator.EQ,
				constant);

		// Then it holds the constant itself, compared with case
		assertValidatedFrom(FilterMother.directionEqualTo(), List.of(constant), false, filter);
	}

	@Test
	void rejectsAMissingConstant() {
		// Given no constant of an enum
		SortDirection missing = null;

		// When a filter is created with it
		// Then it is rejected
		assertThatNullPointerException()
				.isThrownBy(() -> ValidatedFilter.of(FilterMother.field(), FilterOperator.EQ, missing))
				.withMessage("constant must not be null");
	}

	@Test
	void rejectsAnOperatorThatDoesNotTakeASingleConstant() {
		// When a filter between values is created with a constant of an enum
		// Then it is rejected in that filter, because between takes two
		assertRejectedAsWrongNumberOfValues(FilterMother.field(), FilterOperator.BETWEEN, "2", 1,
				() -> ValidatedFilter.of(FilterMother.field(), FilterOperator.BETWEEN, SortDirection.DESC));
	}

	@Test
	void rejectsAMissingValueObject() {
		// Given no value object
		Version missing = null;

		// When a filter is created with it
		// Then it is rejected
		assertThatNullPointerException()
				.isThrownBy(() -> ValidatedFilter.of(FilterMother.field(), FilterOperator.EQ, missing))
				.withMessage("value must not be null");
	}

	@Test
	void rejectsAnOperatorThatDoesNotTakeASingleValue() {
		// Given a value object
		Version value = VersionMother.stored();

		// When a filter between values is created with it
		// Then it is rejected in that filter, because between takes two
		assertRejectedAsWrongNumberOfValues(FilterMother.field(), FilterOperator.BETWEEN, "2", 1,
				() -> ValidatedFilter.of(FilterMother.field(), FilterOperator.BETWEEN, value));
	}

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

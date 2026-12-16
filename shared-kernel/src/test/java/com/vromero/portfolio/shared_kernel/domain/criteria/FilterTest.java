package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertCreatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsBlankField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsMissingField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsMissingOperator;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsMissingValues;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsNullValue;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsWrongNumberOfValues;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;

class FilterTest {

	@Test
	void createsFromAFieldAnOperatorAndItsValues() {
		// Given a field and two values
		String field = FilterMother.field();
		List<String> values = FilterMother.values(2);

		// When a filter between them is created
		Filter filter = Filter.of(field, FilterOperator.BETWEEN, values);

		// Then it holds them
		assertCreatedFrom(field, FilterOperator.BETWEEN, values, filter);
	}

	@Test
	void createsFromASingleValue() {
		// Given a field and a value
		String field = FilterMother.field();
		String value = FilterMother.value();

		// When a filter equal to the value is created
		Filter filter = Filter.of(field, FilterOperator.EQ, value);

		// Then it holds the value as its only one
		assertCreatedFrom(field, FilterOperator.EQ, List.of(value), filter);
	}

	@Test
	void keepsItsValuesWhenTheGivenListChanges() {
		// Given a filter created from a list that is changed afterwards
		List<String> values = new ArrayList<>(FilterMother.values(2));
		Filter filter = Filter.of(FilterMother.field(), FilterOperator.IN, values);

		// When the list is changed
		values.add(FilterMother.value());

		// Then the filter keeps its values
		assertCreatedFrom(FilterMother.field(), FilterOperator.IN, FilterMother.values(2), filter);
	}

	@Test
	void isEqualWhenItsPartsAreEqual() {
		// Given two filters with the same parts
		Filter filter = FilterMother.equalTo();
		Filter other = Filter.of(filter.field(), filter.operator(), filter.values());

		// When they are compared
		// Then they are equal
		assertEquals(filter, other);
	}

	@Test
	void rejectsMissingField() {
		// When a filter is created without a field
		// Then it is rejected as missing
		assertRejectedAsMissingField(() -> Filter.of(null, FilterOperator.EQ, FilterMother.value()));
	}

	@Test
	void rejectsBlankField() {
		// When a filter is created with a blank field
		// Then it is rejected as blank
		assertRejectedAsBlankField(() -> Filter.of(TextMother.blank(), FilterOperator.EQ, FilterMother.value()));
	}

	@Test
	void rejectsMissingOperator() {
		// When a filter is created without an operator
		// Then it is rejected as missing
		assertRejectedAsMissingOperator(() -> Filter.of(FilterMother.field(), null, FilterMother.value()));
	}

	@Test
	void rejectsMissingValues() {
		// When a filter is created without values
		// Then it is rejected as missing
		assertRejectedAsMissingValues(() -> Filter.of(FilterMother.field(), FilterOperator.IN, (List<String>) null));
	}

	@Test
	void rejectsMissingSingleValue() {
		// When a filter is created without its single value
		// Then it is rejected as missing
		assertRejectedAsMissingValues(() -> Filter.of(FilterMother.field(), FilterOperator.EQ, (String) null));
	}

	@Test
	void rejectsANullValue() {
		// Given values whose second one is null
		List<String> values = Arrays.asList(FilterMother.value(), null);

		// When a filter is created with them
		// Then it is rejected because of that value
		assertRejectedAsNullValue(1, () -> Filter.of(FilterMother.field(), FilterOperator.IN, values));
	}

	@Test
	void rejectsAWrongNumberOfValues() {
		// Given a single value
		List<String> values = FilterMother.values(1);

		// When a filter between values is created with it
		// Then it is rejected in that filter, because between takes two
		assertRejectedAsWrongNumberOfValues(FilterMother.field(), FilterOperator.BETWEEN, "2", 1,
				() -> Filter.of(FilterMother.field(), FilterOperator.BETWEEN, values));
	}

	@Test
	void rejectsTooManyValuesForAList() {
		// Given more values than a list takes
		List<String> values = FilterMother.values(FilterOperator.MAX_LIST_VALUES + 1);

		// When a filter in those values is created
		// Then it is rejected in that filter, because of the number of values
		assertRejectedAsWrongNumberOfValues(FilterMother.field(), FilterOperator.IN, "between 1 and 100", values.size(),
				() -> Filter.of(FilterMother.field(), FilterOperator.IN, values));
	}

}

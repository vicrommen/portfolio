package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterOperatorAssertions.assertRejectedAsWrongNumberOfValues;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class FilterOperatorTest {

	private static final String FIELD = "createdAt";

	@ParameterizedTest
	@EnumSource(value = FilterOperator.class, names = { "EQ", "NE", "GT", "GTE", "LT", "LTE", "CONTAINS" })
	void comparisonsTakeASingleValue(FilterOperator operator) {
		// Given an operator that compares with one value
		// When its number of values is required
		// Then it takes exactly one
		assertThatNoException().isThrownBy(() -> operator.requireAccepts(FIELD, "sample", values(1)));
		assertRejectedAsWrongNumberOfValues(FIELD, operator, "sample", "1", 0,
				() -> operator.requireAccepts(FIELD, "sample", values(0)));
		assertRejectedAsWrongNumberOfValues(FIELD, operator, "sample", "1", 2,
				() -> operator.requireAccepts(FIELD, "sample", values(2)));
	}

	@ParameterizedTest
	@EnumSource(value = FilterOperator.class, names = { "IN", "NIN" })
	void listsTakeFromOneToAHundredValues(FilterOperator operator) {
		// Given an operator that compares with a list of values
		// When its number of values is required
		// Then it takes from 1 to 100
		assertThatNoException().isThrownBy(() -> operator.requireAccepts(FIELD, "sample", values(1)));
		assertThatNoException().isThrownBy(() -> operator.requireAccepts(FIELD, "sample", values(100)));
		assertRejectedAsWrongNumberOfValues(FIELD, operator, "sample", "between 1 and 100", 0,
				() -> operator.requireAccepts(FIELD, "sample", values(0)));
		assertRejectedAsWrongNumberOfValues(FIELD, operator, "sample", "between 1 and 100", 101,
				() -> operator.requireAccepts(FIELD, "sample", values(101)));
	}

	@ParameterizedTest
	@EnumSource(value = FilterOperator.class, names = "BETWEEN")
	void betweenTakesTwoValues(FilterOperator operator) {
		// Given the between operator
		// When its number of values is required
		// Then it takes exactly two
		assertThatNoException().isThrownBy(() -> operator.requireAccepts(FIELD, "sample", values(2)));
		assertRejectedAsWrongNumberOfValues(FIELD, operator, "sample", "2", 1,
				() -> operator.requireAccepts(FIELD, "sample", values(1)));
		assertRejectedAsWrongNumberOfValues(FIELD, operator, "sample", "2", 3,
				() -> operator.requireAccepts(FIELD, "sample", values(3)));
	}

	private static List<String> values(int count) {
		return Collections.nCopies(count, "value");
	}

}

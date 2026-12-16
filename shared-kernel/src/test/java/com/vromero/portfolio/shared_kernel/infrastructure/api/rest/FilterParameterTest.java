package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

class FilterParameterTest {

	@Test
	void readsTheFieldAndTheOperatorOfAParameter() {
		// When the name of the parameter of a filter is read
		Optional<FilterParameter> parameter = FilterParameter.parse("createdAt[lt]");

		// Then it is its field and its operator
		assertThat(parameter).contains(new FilterParameter("createdAt", FilterOperator.LT));
	}

	@ParameterizedTest
	@EnumSource(FilterOperator.class)
	void readsEveryOperatorInLowercase(FilterOperator operator) {
		// When a parameter with the operator in lowercase is read
		Optional<FilterParameter> parameter = FilterParameter.parse("status[" + operator.name().toLowerCase() + "]");

		// Then it is a filter with that operator
		assertThat(parameter).contains(new FilterParameter("status", operator));
	}

	@ParameterizedTest
	@ValueSource(strings = { "status", "status[like]", "status[EQ]", "status[]", "[eq]", "sta tus[eq]", "status[eq]x",
			"status[eq][ne]", "1status[eq]" })
	void readsNoFilterFromANameThatIsNotTheOneOfAFilter(String name) {
		// When a name that is not the one of a filter is read
		Optional<FilterParameter> parameter = FilterParameter.parse(name);

		// Then it is no filter
		assertThat(parameter).isEmpty();
	}

	@Test
	void writesTheParameterAsTheQueryStringDoes() {
		// Given the field and the operator of a filter
		FilterParameter parameter = new FilterParameter("createdAt", FilterOperator.BETWEEN);

		// When its name is written
		String name = parameter.name();

		// Then it is its field and its operator in lowercase, in brackets
		assertThat(name).isEqualTo("createdAt[between]");
	}

}

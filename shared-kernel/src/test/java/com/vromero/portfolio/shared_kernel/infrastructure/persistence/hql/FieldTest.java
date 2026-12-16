package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.ValueParserAssertions.assertRejectedAsMalformedInstant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.utils.mothers.hql.FieldsMother;

class FieldTest {

	private static final String JANUARY = "2026-01-01T00:00:00Z";
	private static final String FEBRUARY = "2026-02-01T00:00:00Z";

	@Test
	void convertsEveryValueOfAFilterWithItsParser() {
		// Given a field whose values are instants, and a filter on it with two values
		Field field = FieldsMother.createdAt();
		Filter filter = Filter.of("createdAt", FilterOperator.BETWEEN, List.of(JANUARY, FEBRUARY));

		// When the values of the filter are converted
		List<Object> parameters = field.convert(filter);

		// Then it returns the parameters to bind, in the same order
		assertThat(parameters).containsExactly(Instant.parse(JANUARY), Instant.parse(FEBRUARY));
	}

	@Test
	void rejectsAnInvalidValueInItsFilter() {
		// Given a filter on a field whose values are instants, with a second value that is not one
		Field field = FieldsMother.createdAt();
		Filter filter = Filter.of("createdAt", FilterOperator.BETWEEN, List.of(JANUARY, "yesterday"));

		// When its values are converted
		// Then it is rejected in that filter, as its parser rejects the value
		assertRejectedInFilter("createdAt", FilterOperator.BETWEEN,
				cause -> assertRejectedAsMalformedInstant("createdAt", "yesterday", cause), () -> field.convert(filter));
	}

	@Test
	void letsAProgrammingErrorOfItsParserThrough() {
		// Given a field whose parser fails with an error that is not a rejection of the domain
		Field field = Field.filterable("createdAt", "o.createdAt", (name, text) -> {
			throw new IllegalStateException("broken parser");
		}, FilterOperator.EQ);
		Filter filter = Filter.of("createdAt", FilterOperator.EQ, JANUARY);

		// When the values of a filter on it are converted
		// Then the error goes through as it is, not as a rejection of the filter
		assertThatIllegalStateException().isThrownBy(() -> field.convert(filter)).withMessage("broken parser");
	}

	@Test
	void comparesWithCaseByDefault() {
		// Given a field declared without ignoring case
		Field field = FieldsMother.status();

		// When it is asked whether it ignores case
		// Then it does not
		assertThat(field.isIgnoringCase()).isFalse();
	}

	@Test
	void keepsItsPartsWhenItIgnoresCase() {
		// Given a field declared ignoring case
		Field field = FieldsMother.name();

		// When its parts are read
		// Then it ignores case and keeps its name and path
		assertThat(field.isIgnoringCase()).isTrue();
		assertThat(field.name()).isEqualTo("name");
		assertThat(field.path()).isEqualTo("o.name");
	}

}

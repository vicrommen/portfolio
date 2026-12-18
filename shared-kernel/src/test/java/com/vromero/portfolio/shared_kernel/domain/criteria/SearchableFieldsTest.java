package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnknownFilterField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedOperator;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedSortField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedFilterAssertions.assertValidatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions.assertRejectedAsMalformedInstant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SearchableFieldsMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;

class SearchableFieldsTest {

	private static final String JANUARY = "2026-01-01T00:00:00Z";
	private static final String FEBRUARY = "2026-02-01T00:00:00Z";

	private final SearchableFields whiteList = SearchableFieldsMother.whiteList();

	@Test
	void returnsTheFiltersItAcceptsInTheSameOrder() {
		// Given two filters on fields of the white list, with operators they support
		Filter equalTo = FilterMother.equalTo();
		Filter between = FilterMother.between();

		// When the white list validates them
		List<ValidatedFilter> validated = whiteList.validate(List.of(equalTo, between), List.of());

		// Then it returns both, in the same order, with their values converted by their fields
		assertThat(validated).hasSize(2);
		assertValidatedFrom(equalTo, List.of(FilterMother.value()), false, validated.get(0));
		assertValidatedFrom(between, List.of(Instant.parse(JANUARY), Instant.parse(FEBRUARY)), false,
				validated.get(1));
	}

	@Test
	void returnsNoFiltersWhenThereAreNone() {
		// When the white list validates a search without filters and with a sortable sort
		List<ValidatedFilter> validated = whiteList.validate(List.of(), List.of(SortMother.newestFirst()));

		// Then it returns no filters
		assertThat(validated).isEmpty();
	}

	@Test
	void tellsAFilterOnAFieldThatIgnoresCase() {
		// Given a filter on a field of the white list that ignores case
		Filter filter = Filter.of("name", FilterOperator.CONTAINS, "Smith");

		// When the white list validates it
		List<ValidatedFilter> validated = whiteList.validate(List.of(filter), List.of());

		// Then the validated filter ignores case
		assertValidatedFrom(filter, List.of("Smith"), true, validated.getFirst());
	}

	@Test
	void rejectsAFilterOnAnUnknownField() {
		// Given a filter on a field that is not in the white list
		Filter filter = Filter.of("password", FilterOperator.EQ, "secret");

		// When the white list validates it
		// Then it is rejected in that filter, as unknown
		assertRejectedInFilter("password", FilterOperator.EQ,
				cause -> assertRejectedAsUnknownFilterField("password", cause),
				() -> whiteList.validate(List.of(filter), List.of()));
	}

	@Test
	void rejectsAFilterWithAnOperatorItsFieldDoesNotSupport() {
		// Given a filter on a field of the white list, with an operator it does not support
		Filter filter = Filter.of(FilterMother.field(), FilterOperator.CONTAINS, FilterMother.value());

		// When the white list validates it
		// Then it is rejected in that filter, with the operators the field supports
		assertRejectedInFilter(FilterMother.field(), FilterOperator.CONTAINS,
				cause -> assertRejectedAsUnsupportedOperator("[EQ, NE, IN, NIN]", FilterOperator.CONTAINS, cause),
				() -> whiteList.validate(List.of(filter), List.of()));
	}

	@Test
	void rejectsAnInvalidValueInItsFilter() {
		// Given a filter on a field whose values are instants, with a second value that is not one
		Filter filter = Filter.of("createdAt", FilterOperator.BETWEEN, List.of(JANUARY, "yesterday"));

		// When the white list validates it
		// Then it is rejected in that filter, as the field rejects the value
		assertRejectedInFilter("createdAt", FilterOperator.BETWEEN,
				cause -> assertRejectedAsMalformedInstant("createdAt", "yesterday", cause),
				() -> whiteList.validate(List.of(filter), List.of()));
	}

	@Test
	void letsAProgrammingErrorOfAParserThrough() {
		// Given a white list whose field fails with an error that is not a rejection of the domain
		SearchableFields broken = SearchableFields.of(SearchableField.filterable("createdAt", (name, text) -> {
			throw new IllegalStateException("broken parser");
		}, FilterOperator.EQ));
		Filter filter = Filter.of("createdAt", FilterOperator.EQ, JANUARY);

		// When it validates a filter on that field
		// Then the error goes through as it is, not as a rejection of the filter
		assertThatIllegalStateException().isThrownBy(() -> broken.validate(List.of(filter), List.of()))
				.withMessage("broken parser");
	}

	@Test
	void rejectsTheFirstInvalidFilter() {
		// Given two filters on fields that are not in the white list
		Filter first = Filter.of("password", FilterOperator.EQ, "secret");
		Filter second = Filter.of("email", FilterOperator.EQ, "someone@example.com");

		// When the white list validates them
		// Then the first one is rejected
		assertRejectedInFilter("password", FilterOperator.EQ,
				cause -> assertRejectedAsUnknownFilterField("password", cause),
				() -> whiteList.validate(List.of(first, second), List.of()));
	}

	@Test
	void rejectsASortOnAnUnknownField() {
		// Given a sort on a field that is not in the white list
		Sort sort = Sort.of("password", SortDirection.ASC);

		// When the white list validates it
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField("password", () -> whiteList.validate(List.of(), List.of(sort)));
	}

	@Test
	void rejectsASortOnAFieldThatIsNotSortable() {
		// Given a sort on a field of the white list that cannot be sorted by
		Sort sort = Sort.of(FilterMother.field(), SortDirection.ASC);

		// When the white list validates it
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField(FilterMother.field(), () -> whiteList.validate(List.of(), List.of(sort)));
	}

	@Test
	void rejectsTheFiltersBeforeTheSorts() {
		// Given an invalid filter and an invalid sort
		Filter filter = Filter.of("password", FilterOperator.EQ, "secret");
		Sort sort = Sort.of("password", SortDirection.ASC);

		// When the white list validates them
		// Then the filter is rejected
		assertRejectedInFilter("password", FilterOperator.EQ,
				cause -> assertRejectedAsUnknownFilterField("password", cause),
				() -> whiteList.validate(List.of(filter), List.of(sort)));
	}

	@Test
	void rejectsTwoFieldsWithTheSameName() {
		// Given two fields with the same name
		SearchableField field = SearchableFieldsMother.status();

		// When a white list is created with both
		// Then it is rejected
		assertThatIllegalStateException().isThrownBy(() -> SearchableFields.of(field, field));
	}

}

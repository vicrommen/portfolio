package com.vromero.portfolio.order_service.order.application.search;

import static com.vromero.portfolio.shared_kernel.utils.assertions.EnumsAssertions.assertRejectedAsUnknown;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsNullFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsMissingOperator;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.search.SearchFilterMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;

class SearchFilterTest {

	@Test
	void convertsEveryFilterIntoTheSameFilter() {
		// Given filters, sent as text
		List<Filter> expected = List.of(FilterMother.equalTo(), FilterMother.between());
		List<SearchFilter> filters = expected.stream().map(SearchFilterMother::from).toList();

		// When they are converted into domain filters
		List<Filter> converted = SearchFilter.toFilters(filters);

		// Then every part of every filter is kept
		assertThat(converted).isEqualTo(expected);
	}

	@Test
	void createsNothingFromMissingFilters() {
		// When missing filters are converted
		// Then there are none, for the criteria to reject as mandatory
		assertNothingCreatedFromNull(() -> SearchFilter.toFilters(null));
	}

	@Test
	void keepsAMissingFilterForTheDomainToReject() {
		// Given filters where the second one is missing
		List<SearchFilter> filters = Arrays.asList(SearchFilterMother.random(), null);

		// When the criteria is built with them
		// Then it rejects the missing one, at its position
		assertRejectedAsNullFilter(1,
				() -> Criteria.of(SearchFilter.toFilters(filters), List.of(), 0, CriteriaMother.size()));
	}

	@Test
	void keepsAMissingOperatorForTheDomainToReject() {
		// Given a filter without operator
		List<SearchFilter> filters = List.of(SearchFilterMother.withOperator(null));

		// When it is converted
		// Then the filter rejects the missing operator
		assertRejectedAsMissingOperator(() -> SearchFilter.toFilters(filters));
	}

	@Test
	void rejectsAnOperatorThatDoesNotExist() {
		// Given a filter whose operator is not the name of any operator
		List<SearchFilter> filters = List.of(SearchFilterMother.withOperator("LIKE"));

		// When it is converted
		// Then it is rejected, listing the operators
		assertRejectedAsUnknown(Filter.OPERATOR, "[EQ, NE, GT, GTE, LT, LTE, CONTAINS, IN, NIN, BETWEEN]", "LIKE",
				() -> SearchFilter.toFilters(filters));
	}

}

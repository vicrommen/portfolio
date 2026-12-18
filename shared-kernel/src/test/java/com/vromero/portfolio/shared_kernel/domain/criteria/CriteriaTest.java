package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertCreatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsMissingFilters;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsMissingSorts;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsNegativePage;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsNullFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsNullSort;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsSizeOutOfRange;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnknownFilterField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedSortField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedCriteriaAssertions.assertValidatedFrom;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SearchableFieldsMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.ValidatedFilterMother;

class CriteriaTest {

	@Test
	void createsFromFiltersSortsAndAPage() {
		// Given filters and sorts
		List<Filter> filters = List.of(FilterMother.equalTo(), FilterMother.between());
		List<Sort> sorts = List.of(SortMother.newestFirst());

		// When the criteria of the second page is created with them
		Criteria criteria = Criteria.of(filters, sorts, 1, CriteriaMother.size());

		// Then it holds them
		assertCreatedFrom(filters, sorts, 1, CriteriaMother.size(), criteria);
	}

	@Test
	void acceptsNoFiltersAndNoSorts() {
		// When a criteria is created without filters or sorts
		Criteria criteria = Criteria.of(List.of(), List.of(), 0, CriteriaMother.size());

		// Then it searches everything, in no particular order
		assertCreatedFrom(List.of(), List.of(), 0, CriteriaMother.size(), criteria);
	}

	@Test
	void acceptsTheSmallestAndLargestSizes() {
		// When criteria are created with the smallest and the largest sizes
		Criteria smallest = Criteria.of(List.of(), List.of(), 0, CriteriaMother.minimumSize());
		Criteria largest = Criteria.of(List.of(), List.of(), 0, CriteriaMother.maximumSize());

		// Then they hold them
		assertCreatedFrom(List.of(), List.of(), 0, CriteriaMother.minimumSize(), smallest);
		assertCreatedFrom(List.of(), List.of(), 0, CriteriaMother.maximumSize(), largest);
	}

	@Test
	void isEqualWhenItsPartsAreEqual() {
		// Given two criteria with the same parts
		Criteria criteria = CriteriaMother.firstPage();
		Criteria other = Criteria.of(criteria.filters(), criteria.sorts(), criteria.page(), criteria.size());

		// When they are compared
		// Then they are equal
		assertEquals(criteria, other);
	}

	@Test
	void rejectsMissingFilters() {
		// When a criteria is created without filters
		// Then it is rejected as missing
		assertRejectedAsMissingFilters(() -> Criteria.of(null, List.of(), 0, CriteriaMother.size()));
	}

	@Test
	void rejectsANullFilter() {
		// Given filters whose second one is null
		List<Filter> filters = Arrays.asList(FilterMother.equalTo(), null);

		// When a criteria is created with them
		// Then it is rejected because of that filter
		assertRejectedAsNullFilter(1, () -> Criteria.of(filters, List.of(), 0, CriteriaMother.size()));
	}

	@Test
	void rejectsMissingSorts() {
		// When a criteria is created without sorts
		// Then it is rejected as missing
		assertRejectedAsMissingSorts(() -> Criteria.of(List.of(), null, 0, CriteriaMother.size()));
	}

	@Test
	void rejectsANullSort() {
		// Given sorts whose first one is null
		List<Sort> sorts = Arrays.asList((Sort) null);

		// When a criteria is created with them
		// Then it is rejected because of that sort
		assertRejectedAsNullSort(0, () -> Criteria.of(List.of(), sorts, 0, CriteriaMother.size()));
	}

	@Test
	void rejectsANegativePage() {
		// When a criteria is created for a page before the first one
		// Then it is rejected as negative
		assertRejectedAsNegativePage(-1, () -> Criteria.of(List.of(), List.of(), -1, CriteriaMother.size()));
	}

	@Test
	void rejectsASizeBelowTheSmallest() {
		// Given a size below the smallest
		int size = CriteriaMother.minimumSize() - 1;

		// When a criteria is created with it
		// Then it is rejected as out of range
		assertRejectedAsSizeOutOfRange(size, () -> Criteria.of(List.of(), List.of(), 0, size));
	}

	@Test
	void rejectsASizeAboveTheLargest() {
		// Given a size above the largest
		int size = CriteriaMother.maximumSize() + 1;

		// When a criteria is created with it
		// Then it is rejected as out of range
		assertRejectedAsSizeOutOfRange(size, () -> Criteria.of(List.of(), List.of(), 0, size));
	}

	@Test
	void isValidatedWithTheFiltersTheWhiteListAcceptsAndItsSortsAndPage() {
		// Given the second page of a search with two filters and a sort, all in the white list
		Criteria criteria = Criteria.of(List.of(FilterMother.equalTo(), FilterMother.between()),
				List.of(SortMother.newestFirst()), 1, CriteriaMother.size());

		// When it is validated against the white list
		ValidatedCriteria validated = criteria.validate(SearchableFieldsMother.whiteList());

		// Then it holds the validated filters, in the same order, and its sorts, page and size
		assertValidatedFrom(criteria, List.of(ValidatedFilterMother.equalTo(), ValidatedFilterMother.between()),
				validated);
	}

	@Test
	void isValidatedWithoutFiltersOrSorts() {
		// Given a search without filters or sorts
		Criteria criteria = Criteria.of(List.of(), List.of(), 0, CriteriaMother.size());

		// When it is validated against the white list
		ValidatedCriteria validated = criteria.validate(SearchableFieldsMother.whiteList());

		// Then it holds no filters, no sorts, and its page and size
		assertValidatedFrom(criteria, List.of(), validated);
	}

	@Test
	void isRejectedWhenAFilterIsNotInTheWhiteList() {
		// Given a search with a filter on a field that is not in the white list
		Filter filter = Filter.of("password", FilterOperator.EQ, "secret");
		Criteria criteria = Criteria.of(List.of(filter), List.of(), 0, CriteriaMother.size());

		// When it is validated against the white list
		// Then it is rejected in that filter, as unknown
		assertRejectedInFilter("password", FilterOperator.EQ,
				cause -> assertRejectedAsUnknownFilterField("password", cause),
				() -> criteria.validate(SearchableFieldsMother.whiteList()));
	}

	@Test
	void isRejectedWhenASortIsNotInTheWhiteList() {
		// Given a search with a sort on a field that is not in the white list
		Sort sort = Sort.of("password", SortDirection.ASC);
		Criteria criteria = Criteria.of(List.of(), List.of(sort), 0, CriteriaMother.size());

		// When it is validated against the white list
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField("password", () -> criteria.validate(SearchableFieldsMother.whiteList()));
	}

	@Test
	void rejectsAMissingWhiteList() {
		// Given a search
		Criteria criteria = CriteriaMother.firstPage();

		// When it is validated without a white list
		// Then it is rejected
		assertThatNullPointerException().isThrownBy(() -> criteria.validate(null))
				.withMessage("whiteList must not be null");
	}

}

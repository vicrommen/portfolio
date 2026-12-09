package com.vromero.portfolio.order_service.order.application.search;

import static com.vromero.portfolio.shared_kernel.utils.assertions.EnumsAssertions.assertRejectedAsUnknown;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertRejectedAsNullSort;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SortAssertions.assertRejectedAsMissingDirection;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.utils.mothers.order.search.SearchSortMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;

class SearchSortTest {

	@Test
	void convertsEverySortIntoTheSameSort() {
		// Given sorts, sent as text
		List<Sort> expected = List.of(SortMother.newestFirst(), Sort.of("total", SortDirection.ASC));
		List<SearchSort> sorts = expected.stream().map(SearchSortMother::from).toList();

		// When they are converted into domain sorts
		List<Sort> converted = SearchSort.toSorts(sorts);

		// Then every part of every sort is kept
		assertThat(converted).isEqualTo(expected);
	}

	@Test
	void createsNothingFromMissingSorts() {
		// When missing sorts are converted
		// Then there are none, for the criteria to reject as mandatory
		assertNothingCreatedFromNull(() -> SearchSort.toSorts(null));
	}

	@Test
	void keepsAMissingSortForTheDomainToReject() {
		// Given sorts where the second one is missing
		List<SearchSort> sorts = Arrays.asList(SearchSortMother.random(), null);

		// When the criteria is built with them
		// Then it rejects the missing one, at its position
		assertRejectedAsNullSort(1,
				() -> Criteria.of(List.of(), SearchSort.toSorts(sorts), 0, CriteriaMother.size()));
	}

	@Test
	void keepsAMissingDirectionForTheDomainToReject() {
		// Given a sort without direction
		List<SearchSort> sorts = List.of(SearchSortMother.withDirection(null));

		// When it is converted
		// Then the sort rejects the missing direction
		assertRejectedAsMissingDirection(() -> SearchSort.toSorts(sorts));
	}

	@Test
	void rejectsADirectionThatDoesNotExist() {
		// Given a sort whose direction is not the name of any direction
		List<SearchSort> sorts = List.of(SearchSortMother.withDirection("UP"));

		// When it is converted
		// Then it is rejected, listing the directions
		assertRejectedAsUnknown(Sort.DIRECTION, "[ASC, DESC]", "UP", () -> SearchSort.toSorts(sorts));
	}

}

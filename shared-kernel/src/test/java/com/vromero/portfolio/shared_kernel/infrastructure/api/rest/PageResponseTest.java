package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;

class PageResponseTest {

	@Test
	void assemblesEveryItemInTheSameOrder() {
		// Given a page of items
		Page<Integer> page = Page.of(List.of(3, 1, 2), 0, 3, 3);

		// When its response is built
		PageResponse<String> response = PageResponse.of(page, item -> "item-" + item);

		// Then every item is assembled, keeping the order
		assertThat(response.items()).containsExactly("item-3", "item-1", "item-2");
	}

	@Test
	void keepsThePageItsSizeAndTheTotalOfItems() {
		// Given the second page of a search
		Page<Integer> page = Page.of(List.of(4, 5, 6), 1, 3, 7);

		// When its response is built
		PageResponse<Integer> response = PageResponse.of(page, item -> item);

		// Then it has the page, its size and the total of items of the search
		assertThat(response.page()).isEqualTo(1);
		assertThat(response.size()).isEqualTo(3);
		assertThat(response.totalItems()).isEqualTo(7);
	}

	@Test
	void countsAPartialLastPage() {
		// Given a search whose last page is not full: 7 items, 3 per page
		Page<Integer> page = Page.of(List.of(1, 2, 3), 0, 3, 7);

		// When its response is built
		PageResponse<Integer> response = PageResponse.of(page, item -> item);

		// Then the partial page is counted
		assertThat(response.totalPages()).isEqualTo(3);
	}

	@Test
	void countsFullPagesExactly() {
		// Given a search whose items fill its pages: 6 items, 3 per page
		Page<Integer> page = Page.of(List.of(1, 2, 3), 0, 3, 6);

		// When its response is built
		PageResponse<Integer> response = PageResponse.of(page, item -> item);

		// Then there is no extra page
		assertThat(response.totalPages()).isEqualTo(2);
	}

	@Test
	void hasNoPagesWhenNothingWasFound() {
		// Given a search that found nothing
		Page<Integer> page = Page.of(List.of(), 0, 20, 0);

		// When its response is built
		PageResponse<String> response = PageResponse.of(page, item -> "item-" + item);

		// Then it has no items and no pages
		assertThat(response.items()).isEmpty();
		assertThat(response.totalPages()).isZero();
	}

}

package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.PageAssertions.assertCreatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.PageAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.PageAssertions.assertRejectedAsMissingItems;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.PageAssertions.assertRejectedAsNegativePage;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.PageAssertions.assertRejectedAsNegativeTotal;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.PageAssertions.assertRejectedAsNullItem;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.PageAssertions.assertRejectedAsSizeOutOfRange;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;

class PageTest {

	@Test
	void createsFromItsItemsAndTotal() {
		// Given the items of the second page and the total of the search
		List<String> items = List.of("first", "second");

		// When the page is created
		Page<String> page = Page.of(items, 1, CriteriaMother.size(), 22);

		// Then it holds them
		assertCreatedFrom(items, 1, CriteriaMother.size(), 22, page);
	}

	@Test
	void acceptsAnEmptyPage() {
		// When a page is created for a search without results
		Page<String> page = Page.of(List.of(), 0, CriteriaMother.size(), 0);

		// Then it has no items
		assertCreatedFrom(List.of(), 0, CriteriaMother.size(), 0, page);
	}

	@Test
	void isEqualWhenItsPartsAreEqual() {
		// Given two pages with the same parts
		Page<String> page = Page.of(List.of("first"), 0, CriteriaMother.size(), 1);
		Page<String> other = Page.of(List.of("first"), 0, CriteriaMother.size(), 1);

		// When they are compared
		// Then they are equal
		assertEquals(page, other);
	}

	@Test
	void rejectsMissingItems() {
		// When a page is created without items
		// Then it is rejected as missing
		assertRejectedAsMissingItems(() -> Page.of(null, 0, CriteriaMother.size(), 0));
	}

	@Test
	void rejectsANullItem() {
		// Given items whose second one is null
		List<String> items = Arrays.asList("first", null);

		// When a page is created with them
		// Then it is rejected because of that item
		assertRejectedAsNullItem(1, () -> Page.of(items, 0, CriteriaMother.size(), 2));
	}

	@Test
	void rejectsANegativePage() {
		// When a page before the first one is created
		// Then it is rejected as negative
		assertRejectedAsNegativePage(-1, () -> Page.of(List.of(), -1, CriteriaMother.size(), 0));
	}

	@Test
	void rejectsASizeOutOfRange() {
		// Given a size above the largest
		int size = CriteriaMother.maximumSize() + 1;

		// When a page is created with it
		// Then it is rejected as out of range
		assertRejectedAsSizeOutOfRange(size, () -> Page.of(List.of(), 0, size, 0));
	}

	@Test
	void rejectsANegativeTotal() {
		// When a page is created with a negative total
		// Then it is rejected as negative
		assertRejectedAsNegativeTotal(-1L, () -> Page.of(List.of(), 0, CriteriaMother.size(), -1));
	}

}

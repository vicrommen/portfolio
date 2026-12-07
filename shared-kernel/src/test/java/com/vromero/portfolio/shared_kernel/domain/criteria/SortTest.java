package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SortAssertions.assertCreatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SortAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SortAssertions.assertRejectedAsBlankField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SortAssertions.assertRejectedAsMissingDirection;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SortAssertions.assertRejectedAsMissingField;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;

class SortTest {

	@Test
	void createsFromAFieldAndADirection() {
		// Given a field
		String field = SortMother.field();

		// When a sort by it, ascending, is created
		Sort sort = Sort.of(field, SortDirection.ASC);

		// Then it holds the field and the direction
		assertCreatedFrom(field, SortDirection.ASC, sort);
	}

	@Test
	void isEqualWhenItsPartsAreEqual() {
		// Given two sorts with the same parts
		Sort sort = SortMother.newestFirst();
		Sort other = Sort.of(sort.field(), sort.direction());

		// When they are compared
		// Then they are equal
		assertEquals(sort, other);
	}

	@Test
	void rejectsMissingField() {
		// When a sort is created without a field
		// Then it is rejected as missing
		assertRejectedAsMissingField(() -> Sort.of(null, SortDirection.ASC));
	}

	@Test
	void rejectsBlankField() {
		// When a sort is created with a blank field
		// Then it is rejected as blank
		assertRejectedAsBlankField(() -> Sort.of(TextMother.blank(), SortDirection.ASC));
	}

	@Test
	void rejectsMissingDirection() {
		// When a sort is created without a direction
		// Then it is rejected as missing
		assertRejectedAsMissingDirection(() -> Sort.of(SortMother.field(), null));
	}

}

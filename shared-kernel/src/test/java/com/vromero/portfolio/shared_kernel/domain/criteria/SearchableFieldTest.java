package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldAssertions.assertDeclaredAs;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldAssertions.assertEqualsButIgnoringCase;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldAssertions.assertEqualsButSortable;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SearchableFieldsMother;

class SearchableFieldTest {

	private static final ValueParser TEXT = (name, text) -> text;

	@Test
	void isDeclaredNotSortableAndComparingWithCase() {
		// When a field is declared with a name, a parser and its operators
		SearchableField field = SearchableField.filterable("status", TEXT, FilterOperator.EQ, FilterOperator.IN);

		// Then it holds them, cannot be sorted by and does not ignore case
		assertDeclaredAs("status", TEXT, Set.of(FilterOperator.EQ, FilterOperator.IN), false, false, field);
	}

	@Test
	void keepsItsPartsWhenItIsSortable() {
		// Given a field
		SearchableField field = SearchableFieldsMother.status();

		// When it is declared sortable
		SearchableField sortable = field.andSortable();

		// Then it can be sorted by, and keeps the rest of its parts
		assertEqualsButSortable(field, sortable);
	}

	@Test
	void keepsItsPartsWhenItIgnoresCase() {
		// Given a sortable field
		SearchableField field = SearchableFieldsMother.status().andSortable();

		// When it is declared ignoring case
		SearchableField ignoringCase = field.ignoringCase();

		// Then it ignores case, and keeps the rest of its parts
		assertEqualsButIgnoringCase(field, ignoringCase);
	}

	@Test
	void doesNotChangeTheFieldItIsDeclaredFrom() {
		// Given a field
		SearchableField field = SearchableFieldsMother.status();

		// When it is declared sortable and ignoring case
		field.andSortable().ignoringCase();

		// Then the original field is unchanged
		assertDeclaredAs(field.name(), field.parser(), field.operators(), false, false, field);
	}

	@Test
	void rejectsAMissingName() {
		// When a field is declared without a name
		// Then it is rejected
		assertThatNullPointerException()
				.isThrownBy(() -> SearchableField.filterable(null, TEXT, FilterOperator.EQ))
				.withMessage("name must not be null");
	}

	@Test
	void rejectsAMissingParser() {
		// When a field is declared without a parser
		// Then it is rejected
		assertThatNullPointerException()
				.isThrownBy(() -> SearchableField.filterable("status", null, FilterOperator.EQ))
				.withMessage("parser must not be null");
	}

}

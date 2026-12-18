package com.vromero.portfolio.shared_kernel.utils.assertions.criteria;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.SearchableField;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValueParser;

/**
 * Reusable assertions for {@link SearchableField}.
 */
public final class SearchableFieldAssertions {

	private SearchableFieldAssertions() {
	}

	/**
	 * Checks every part of the declaration of the field: its name, its parser (the same instance), its
	 * operators, and whether it is sortable and ignores case.
	 */
	public static void assertDeclaredAs(String name, ValueParser parser, Set<FilterOperator> operators,
			boolean sortable, boolean ignoringCase, SearchableField actual) {
		assertThat(actual.name()).isEqualTo(name);
		assertThat(actual.parser()).isSameAs(parser);
		assertThat(actual.operators()).isEqualTo(operators);
		assertThat(actual.isSortable()).isEqualTo(sortable);
		assertThat(actual.isIgnoringCase()).isEqualTo(ignoringCase);
	}

	/** Checks that the field is the original one, except that it can be sorted by. */
	public static void assertEqualsButSortable(SearchableField original, SearchableField actual) {
		assertDeclaredAs(original.name(), original.parser(), original.operators(), true, original.isIgnoringCase(),
				actual);
	}

	/** Checks that the field is the original one, except that it ignores case. */
	public static void assertEqualsButIgnoringCase(SearchableField original, SearchableField actual) {
		assertDeclaredAs(original.name(), original.parser(), original.operators(), original.isSortable(), true,
				actual);
	}

}

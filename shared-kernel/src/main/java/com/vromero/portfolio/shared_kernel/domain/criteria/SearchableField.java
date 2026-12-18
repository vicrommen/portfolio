package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * A searchable field of an aggregate, declared in the white list of a search (ADR-0062): its public
 * name, the {@link ValueParser} that reads each value and validates it with the value object of the
 * field, the operators it supports, whether it can be sorted by, and whether text is compared
 * ignoring case. The white list ({@link SearchableFields}) checks filters and sorts against it.
 */
public final class SearchableField {

	private final String name;
	private final ValueParser parser;
	private final Set<FilterOperator> operators;
	private final boolean sortable;
	private final boolean ignoringCase;

	private SearchableField(String name, ValueParser parser, Set<FilterOperator> operators, boolean sortable,
			boolean ignoringCase) {
		this.name = name;
		this.parser = parser;
		this.operators = operators;
		this.sortable = sortable;
		this.ignoringCase = ignoringCase;
	}

	/**
	 * A field that can be filtered with the given operators, and not sorted by.
	 *
	 * @param name the public name of the field, as filters and sorts name it (for example,
	 * {@code createdAt})
	 * @param parser reads each value of a filter and validates it with the value object of the field
	 */
	public static SearchableField filterable(String name, ValueParser parser, FilterOperator first,
			FilterOperator... rest) {
		return new SearchableField(Objects.requireNonNull(name, "name must not be null"),
				Objects.requireNonNull(parser, "parser must not be null"),
				Collections.unmodifiableSet(EnumSet.of(first, rest)), false, false);
	}

	/** The same field, which can also be sorted by. */
	public SearchableField andSortable() {
		return new SearchableField(name, parser, operators, true, ignoringCase);
	}

	/** The same field, whose text is compared ignoring case. */
	public SearchableField ignoringCase() {
		return new SearchableField(name, parser, operators, sortable, true);
	}

	public String name() {
		return name;
	}

	public ValueParser parser() {
		return parser;
	}

	public Set<FilterOperator> operators() {
		return operators;
	}

	public boolean isSortable() {
		return sortable;
	}

	public boolean isIgnoringCase() {
		return ignoringCase;
	}

	@Override
	public String toString() {
		return name + " " + operators + (sortable ? ", sortable" : "") + (ignoringCase ? ", ignoring case" : "");
	}

}

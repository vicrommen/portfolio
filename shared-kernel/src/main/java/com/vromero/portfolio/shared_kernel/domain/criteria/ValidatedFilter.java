package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.List;
import java.util.Objects;

/**
 * A {@link Filter} accepted by the white list of a search ({@link Criteria#validate}): its field is
 * searchable, the field supports its operator, and each value has been converted by the value object
 * of the field, so it holds what the value object holds (for example, a {@code UUID} or an
 * {@code Instant}) or the constant of an enum, never raw text to parse again.
 * <p>
 * It also tells whether its field compares text ignoring case, as the white list declares it, so
 * that every adapter runs the same search.
 * <p>
 * It can only be obtained through {@link Criteria#validate}, inside a {@link ValidatedCriteria}.
 */
public final class ValidatedFilter {

	private final String field;
	private final FilterOperator operator;
	private final List<Object> values;
	private final boolean ignoringCase;

	/**
	 * Only {@link Criteria#validate} builds it, from a filter that is already valid and values the
	 * white list has converted, so nothing is validated again.
	 */
	ValidatedFilter(String field, FilterOperator operator, List<Object> values, boolean ignoringCase) {
		this.field = Objects.requireNonNull(field);
		this.operator = Objects.requireNonNull(operator);
		this.values = List.copyOf(values);
		this.ignoringCase = ignoringCase;
	}

	/** The public name of the field, as the filter and the white list name it (for example, {@code createdAt}). */
	public String field() {
		return field;
	}

	public FilterOperator operator() {
		return operator;
	}

	/** The converted values, in the order of the filter, as many as its operator takes. */
	public List<Object> values() {
		return values;
	}

	/** Whether the text of the field is compared ignoring case. */
	public boolean isIgnoringCase() {
		return ignoringCase;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof ValidatedFilter filter && field.equals(filter.field) && operator == filter.operator
				&& values.equals(filter.values) && ignoringCase == filter.ignoringCase;
	}

	@Override
	public int hashCode() {
		return Objects.hash(field, operator, values, ignoringCase);
	}

	@Override
	public String toString() {
		return field + " " + operator + " " + values + (ignoringCase ? " ignoring case" : "");
	}

}

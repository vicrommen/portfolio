package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.List;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;

/**
 * A condition of a search: a field, an operator and its values. The field and the values are still
 * raw text: the white list of the adapter checks that the field and the operator are searchable and
 * converts each value with the value object of the field (ADR-0039).
 * <p>
 * Invariants: the field is a single-line text of at most {@link TextSize#SHORT} characters, the
 * operator is mandatory, and the values are as many as the operator takes, none of them null. A wrong
 * number of values is rejected with an {@link InvalidFilterException}.
 */
public final class Filter {

	private static final String FIELD = "criteria.filter.field";
	private static final String OPERATOR = "criteria.filter.operator";
	private static final String VALUES = "criteria.filter.values";

	private final String field;
	private final FilterOperator operator;
	private final List<String> values;

	private Filter(String field, FilterOperator operator, List<String> values) {
		this.field = ValueUtils.of(FIELD, field, TextSize.SHORT).value();
		this.operator = Validations.requireNonNull(ValueUtils.of(OPERATOR, operator));
		this.values = requireValuesAcceptedBy(this.field, operator, values);
	}

	/**
	 * Returns an immutable copy of the values, rejecting them if they are null, have a null element or
	 * are not as many as the operator takes. A wrong number of values is rejected in the filter
	 * ({@link InvalidFilterException}), so that it tells which filter it was.
	 */
	private static List<String> requireValuesAcceptedBy(String field, FilterOperator operator, List<String> values) {
		List<String> required = Lists.require(ValueUtils.of(VALUES, values));
		operator.requireAccepts(field, VALUES, required);
		return required;
	}

	public static Filter of(String field, FilterOperator operator, List<String> values) {
		return new Filter(field, operator, values);
	}

	/** A filter with a single value, such as {@code EQ} or {@code GT}. */
	public static Filter of(String field, FilterOperator operator, String value) {
		return new Filter(field, operator, List.of(Validations.requireNonNull(ValueUtils.of(VALUES, value))));
	}

	public String field() {
		return field;
	}

	public FilterOperator operator() {
		return operator;
	}

	public List<String> values() {
		return values;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof Filter filter && field.equals(filter.field) && operator == filter.operator
				&& values.equals(filter.values);
	}

	@Override
	public int hashCode() {
		return Objects.hash(field, operator, values);
	}

	@Override
	public String toString() {
		return field + " " + operator + " " + values;
	}

}

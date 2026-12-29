package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.List;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * A {@link Filter} accepted by the white list of a search ({@link Criteria#validate}): its field is
 * searchable, the field supports its operator, and each value has been converted by the value object
 * of the field, so it holds what the value object holds (for example, a {@code UUID} or an
 * {@code Instant}) or the constant of an enum, never raw text to parse again.
 * <p>
 * It also tells whether its field compares text ignoring case, as the white list declares it, so
 * that every adapter runs the same search.
 * <p>
 * A filter of a client can only be obtained through {@link Criteria#validate}, inside a
 * {@link ValidatedCriteria}. A filter set by the application itself is created with {@code of}, from a
 * value object or a constant of an enum, so its value is valid too.
 */
public final class ValidatedFilter {

	private static final String VALUES = "criteria.filter.values";

	private final String field;
	private final FilterOperator operator;
	private final List<Object> values;
	private final boolean ignoringCase;

	/**
	 * Built by {@link Criteria#validate}, from a filter that is already valid and values the white list
	 * has converted, and by {@code of}, from a value that is already valid, so nothing is validated again.
	 */
	ValidatedFilter(String field, FilterOperator operator, List<Object> values, boolean ignoringCase) {
		this.field = Objects.requireNonNull(field);
		this.operator = Objects.requireNonNull(operator);
		this.values = List.copyOf(values);
		this.ignoringCase = ignoringCase;
	}

	/**
	 * A filter set by the application, not by a client, so no white list checks it: the field compared
	 * with the value of the value object (for example, the product whose movements are searched). Text is
	 * compared with case. It is added to a search with {@link ValidatedCriteria#add}.
	 *
	 * @throws InvalidFilterException wrapping a {@link WrongNumberOfFilterValuesException} if the
	 *         operator does not take a single value
	 */
	public static ValidatedFilter of(String field, FilterOperator operator, Value<?> value) {
		Objects.requireNonNull(value, "value must not be null");
		return ofSingleValue(field, operator, value.value());
	}

	/**
	 * A filter set by the application, as {@link #of(String, FilterOperator, Value)}, that compares the
	 * field with a constant of an enum (for example, the status that every result must have). An enum is a
	 * closed set, so its constants are always valid.
	 *
	 * @throws InvalidFilterException wrapping a {@link WrongNumberOfFilterValuesException} if the
	 *         operator does not take a single value
	 */
	public static ValidatedFilter of(String field, FilterOperator operator, Enum<?> constant) {
		Objects.requireNonNull(constant, "constant must not be null");
		return ofSingleValue(field, operator, constant);
	}

	private static ValidatedFilter ofSingleValue(String field, FilterOperator operator, Object value) {
		List<Object> values = List.of(value);
		operator.requireAccepts(field, VALUES, values);
		return new ValidatedFilter(field, operator, values, false);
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

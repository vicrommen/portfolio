package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.List;

/**
 * Comparison of a {@link Filter}, with the number of values it takes. {@code IN} and {@code NIN}
 * take at most {@link #MAX_LIST_VALUES} values, so a single filter cannot list a whole table.
 */
public enum FilterOperator {

	EQ(1, 1),
	NE(1, 1),
	GT(1, 1),
	GTE(1, 1),
	LT(1, 1),
	LTE(1, 1),
	/** The field contains the value as text. */
	CONTAINS(1, 1),
	IN(1, FilterOperator.MAX_LIST_VALUES),
	NIN(1, FilterOperator.MAX_LIST_VALUES),
	/** Between two values, both included. */
	BETWEEN(2, 2);

	/** Maximum number of values of {@code IN} and {@code NIN}. */
	public static final int MAX_LIST_VALUES = 100;

	private final int minValues;
	private final int maxValues;

	FilterOperator(int minValues, int maxValues) {
		this.minValues = minValues;
		this.maxValues = maxValues;
	}

	public int minValues() {
		return minValues;
	}

	public int maxValues() {
		return maxValues;
	}

	/**
	 * Rejects the values of a filter if the operator does not take that many. The rejection is
	 * reported in the filter of the given field and this operator, and named after the given name.
	 *
	 * @param field the field of the filter (for example, {@code createdAt})
	 * @param name public name of the values, used to name the rejection
	 * @throws InvalidFilterException wrapping a {@link WrongNumberOfFilterValuesException} if there
	 *         are fewer or more values than the operator takes
	 */
	public void requireAccepts(String field, String name, List<?> values) {
		int count = values.size();
		if (count < minValues || count > maxValues) {
			throw new InvalidFilterException(field, this, new WrongNumberOfFilterValuesException(name, this, count));
		}
	}

}

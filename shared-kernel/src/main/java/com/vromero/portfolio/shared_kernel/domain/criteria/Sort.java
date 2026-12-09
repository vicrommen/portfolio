package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;

/**
 * An order of the results of a search: a field and a direction. The white list of the adapter
 * checks that the field can be sorted by (ADR-0039).
 * <p>
 * Invariants: the field is a single-line text of at most {@link TextSize#SHORT} characters, and the
 * direction is mandatory.
 */
public final class Sort {

	private static final String FIELD = "criteria.sort.field";
	/** Public name of the direction, also used when it is read from text. */
	public static final String DIRECTION = "criteria.sort.direction";

	private final String field;
	private final SortDirection direction;

	private Sort(String field, SortDirection direction) {
		this.field = ValueUtils.of(FIELD, field, TextSize.SHORT).value();
		this.direction = Validations.requireNonNull(ValueUtils.of(DIRECTION, direction));
	}

	public static Sort of(String field, SortDirection direction) {
		return new Sort(field, direction);
	}

	public String field() {
		return field;
	}

	public SortDirection direction() {
		return direction;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		return other instanceof Sort sort && field.equals(sort.field) && direction == sort.direction;
	}

	@Override
	public int hashCode() {
		return Objects.hash(field, direction);
	}

	@Override
	public String toString() {
		return field + " " + direction;
	}

}

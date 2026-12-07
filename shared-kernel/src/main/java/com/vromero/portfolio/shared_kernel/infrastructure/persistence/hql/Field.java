package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedFilterOperatorException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedSortFieldException;

/**
 * A searchable field of an aggregate, declared in its white list (ADR-0039): its public name, its
 * HQL path, the operators it supports, the converter that validates each value with the value
 * object of the field and returns the parameter to bind, whether it can be sorted by, and whether
 * text is compared ignoring case.
 */
public final class Field {

	private static final String FILTER_OPERATOR = "criteria.filter.operator";
	private static final String SORT_FIELD = "criteria.sort.field";

	private final String name;
	private final String path;
	private final Function<String, ?> converter;
	private final Set<FilterOperator> operators;
	private final boolean sortable;
	private final boolean ignoringCase;

	private Field(String name, String path, Function<String, ?> converter, Set<FilterOperator> operators,
			boolean sortable, boolean ignoringCase) {
		this.name = Objects.requireNonNull(name);
		this.path = Objects.requireNonNull(path);
		this.converter = Objects.requireNonNull(converter);
		this.operators = Set.copyOf(operators);
		this.sortable = sortable;
		this.ignoringCase = ignoringCase;
	}

	/** A field that can be filtered with the given operators, and not sorted by. */
	public static Field filterable(String name, String path, Function<String, ?> converter, FilterOperator first,
			FilterOperator... rest) {
		return new Field(name, path, converter, EnumSet.of(first, rest), false, false);
	}

	/** The same field, which can also be sorted by. */
	public Field andSortable() {
		return new Field(name, path, converter, operators, true, ignoringCase);
	}

	/** The same field, whose text is compared ignoring case. */
	public Field ignoringCase() {
		return new Field(name, path, converter, operators, sortable, true);
	}

	/**
	 * Rejects the operator if the field does not support it.
	 *
	 * @throws UnsupportedFilterOperatorException if the operator is not supported
	 */
	public void requireSupports(FilterOperator operator) {
		if (!operators.contains(operator)) {
			throw new UnsupportedFilterOperatorException(FILTER_OPERATOR, name, EnumSet.copyOf(operators), operator);
		}
	}

	/**
	 * Rejects sorting by the field if it cannot be sorted by.
	 *
	 * @throws UnsupportedSortFieldException if the field is not sortable
	 */
	public void requireSortable() {
		if (!sortable) {
			throw new UnsupportedSortFieldException(SORT_FIELD, name);
		}
	}

	/**
	 * The parameter to bind for a raw value, validated by the converter of the field. Invalid values
	 * fail with the exceptions of the value object of the field.
	 */
	public Object convert(String value) {
		return converter.apply(value);
	}

	public String name() {
		return name;
	}

	public String path() {
		return path;
	}

	public boolean isIgnoringCase() {
		return ignoringCase;
	}

	@Override
	public String toString() {
		return name + " (" + path + ")";
	}

}

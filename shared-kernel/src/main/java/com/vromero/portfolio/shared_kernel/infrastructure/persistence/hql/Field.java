package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.InvalidFilterException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedFilterOperatorException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedSortFieldException;

/**
 * A searchable field of an aggregate, declared in its white list (ADR-0062): its public name, its
 * HQL path, the operators it supports, the {@link ValueParser} that validates each value with the
 * value object of the field and returns the parameter to bind, whether it can be sorted by, and
 * whether text is compared ignoring case.
 */
public final class Field {

	private static final String FILTER_OPERATOR = "criteria.filter.operator";
	private static final String SORT_FIELD = "criteria.sort.field";

	private final String name;
	private final String path;
	private final ValueParser parser;
	private final Set<FilterOperator> operators;
	private final boolean sortable;
	private final boolean ignoringCase;

	private Field(String name, String path, ValueParser parser, Set<FilterOperator> operators,
			boolean sortable, boolean ignoringCase) {
		this.name = Objects.requireNonNull(name);
		this.path = Objects.requireNonNull(path);
		this.parser = Objects.requireNonNull(parser);
		this.operators = Set.copyOf(operators);
		this.sortable = sortable;
		this.ignoringCase = ignoringCase;
	}

	/** A field that can be filtered with the given operators, and not sorted by. */
	public static Field filterable(String name, String path, ValueParser parser, FilterOperator first,
			FilterOperator... rest) {
		return new Field(name, path, parser, EnumSet.of(first, rest), false, false);
	}

	/** The same field, which can also be sorted by. */
	public Field andSortable() {
		return new Field(name, path, parser, operators, true, ignoringCase);
	}

	/** The same field, whose text is compared ignoring case. */
	public Field ignoringCase() {
		return new Field(name, path, parser, operators, sortable, true);
	}

	/**
	 * Rejects the filter if the field does not support its operator. The rejection tells the filter
	 * ({@link InvalidFilterException}).
	 *
	 * @throws InvalidFilterException wrapping an {@link UnsupportedFilterOperatorException} if the
	 * operator is not supported
	 */
	public void requireSupports(Filter filter) {
		if (!operators.contains(filter.operator())) {
			throw new InvalidFilterException(filter.field(), filter.operator(),
					new UnsupportedFilterOperatorException(FILTER_OPERATOR, EnumSet.copyOf(operators), filter.operator()));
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
	 * The parameters to bind for the values of the filter, in the same order, each one read and
	 * validated by the parser of the field. An invalid value fails with the exception of the domain,
	 * reported in the filter ({@link InvalidFilterException}).
	 *
	 * @throws InvalidFilterException wrapping the rejection of the first invalid value
	 */
	public List<Object> convert(Filter filter) {
		try {
			return filter.values().stream().map(value -> parser.parse(name, value)).toList();
		}
		catch (InvalidValueException rejected) {
			throw new InvalidFilterException(filter.field(), filter.operator(), rejected);
		}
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

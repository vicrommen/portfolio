package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.InvalidFilterException;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnknownFilterFieldException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedFilterOperatorException;
import com.vromero.portfolio.shared_kernel.domain.criteria.UnsupportedSortFieldException;

/**
 * The white list of the searchable fields of an aggregate (ADR-0062). A filter or sort only reaches
 * the query through one of its fields, so names sent by a client never become part of the query.
 */
public final class Fields {

	private static final String FILTER_FIELD = "criteria.filter.field";
	private static final String SORT_FIELD = "criteria.sort.field";

	private final Map<String, Field> byName;

	private Fields(Map<String, Field> byName) {
		this.byName = Map.copyOf(byName);
	}

	/**
	 * The white list with the given fields.
	 *
	 * @throws IllegalStateException if two fields have the same name
	 */
	public static Fields of(Field... fields) {
		return new Fields(Arrays.stream(fields).collect(Collectors.toMap(Field::name, Function.identity())));
	}

	/**
	 * The field of the filter, rejecting the filter if its field is not in the white list or does not
	 * support its operator. The rejection tells the filter ({@link InvalidFilterException}).
	 *
	 * @throws InvalidFilterException wrapping an {@link UnknownFilterFieldException} if the field is
	 * not in the white list, or an {@link UnsupportedFilterOperatorException} if the field does not
	 * support the operator
	 */
	public Field requireFilterable(Filter filter) {
		Field field = byName.get(filter.field());
		if (field == null) {
			throw new InvalidFilterException(filter.field(), filter.operator(),
					new UnknownFilterFieldException(FILTER_FIELD, filter.field()));
		}
		field.requireSupports(filter);
		return field;
	}

	/**
	 * The field of the sort, rejecting the sort if its field is not in the white list or cannot be
	 * sorted by.
	 *
	 * @throws UnsupportedSortFieldException if the field is not in the white list or is not sortable
	 */
	public Field requireSortable(Sort sort) {
		Field field = byName.get(sort.field());
		if (field == null) {
			throw new UnsupportedSortFieldException(SORT_FIELD, sort.field());
		}
		field.requireSortable();
		return field;
	}

}

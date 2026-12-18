package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * The white list of a search (ADR-0062): the fields a filter or a sort may use, each with its
 * operators and the value object of its values. A {@link Criteria} is checked against it with
 * {@link Criteria#validate}, so names sent by a client never reach a read repository unless they
 * are here.
 */
public final class SearchableFields {

	private static final String FILTER_FIELD = "criteria.filter.field";
	private static final String FILTER_OPERATOR = "criteria.filter.operator";
	private static final String SORT_FIELD = "criteria.sort.field";

	private final Map<String, SearchableField> byName;

	private SearchableFields(Map<String, SearchableField> byName) {
		this.byName = Map.copyOf(byName);
	}

	/**
	 * The white list with the given fields.
	 *
	 * @throws IllegalStateException if two fields have the same name
	 */
	public static SearchableFields of(SearchableField... fields) {
		return new SearchableFields(
				Arrays.stream(fields).collect(Collectors.toMap(SearchableField::name, Function.identity())));
	}

	/**
	 * Checks the filters and the sorts of a search against the white list, and returns the filters
	 * accepted, in the same order, with their values converted. The filters are checked first, and
	 * then the sorts; the first rejection is thrown. Every rejection of a filter tells the filter
	 * ({@link InvalidFilterException}).
	 *
	 * @throws InvalidFilterException wrapping an {@link UnknownFilterFieldException} if the field of a
	 * filter is not in the white list, an {@link UnsupportedFilterOperatorException} if its field does
	 * not support its operator, or the rejection of an invalid value
	 * @throws UnsupportedSortFieldException if the field of a sort is not in the white list or is not
	 * sortable
	 */
	List<ValidatedFilter> validate(List<Filter> filters, List<Sort> sorts) {
		List<ValidatedFilter> validatedFilters = filters.stream().map(this::validateFilter).toList();
		sorts.forEach(this::validateSort);
		return validatedFilters;
	}

	private ValidatedFilter validateFilter(Filter filter) {
		SearchableField field = validateField(filter);
		validateOperator(field, filter);
		List<Object> values = validateValues(field, filter);
		return new ValidatedFilter(field.name(), filter.operator(), values, field.isIgnoringCase());
	}

	/**
	 * The field the filter names.
	 *
	 * @throws InvalidFilterException wrapping an {@link UnknownFilterFieldException} if it is not in
	 * the white list
	 */
	private SearchableField validateField(Filter filter) {
		SearchableField field = byName.get(filter.field());
		if (field == null) {
			throw new InvalidFilterException(filter.field(), filter.operator(),
					new UnknownFilterFieldException(FILTER_FIELD, filter.field()));
		}
		return field;
	}

	/**
	 * Rejects the filter if its field does not support its operator.
	 *
	 * @throws InvalidFilterException wrapping an {@link UnsupportedFilterOperatorException}
	 */
	private static void validateOperator(SearchableField field, Filter filter) {
		if (!field.operators().contains(filter.operator())) {
			throw new InvalidFilterException(filter.field(), filter.operator(),
					new UnsupportedFilterOperatorException(FILTER_OPERATOR, field.operators(), filter.operator()));
		}
	}

	/**
	 * The values of the filter, in the same order, each one converted by the parser of its field.
	 *
	 * @throws InvalidFilterException wrapping the rejection of the first invalid value
	 */
	private static List<Object> validateValues(SearchableField field, Filter filter) {
		try {
			return filter.values().stream().map(value -> field.parser().parse(field.name(), value)).toList();
		}
		catch (InvalidValueException rejected) {
			throw new InvalidFilterException(filter.field(), filter.operator(), rejected);
		}
	}

	/**
	 * Rejects the sort if its field is not in the white list or cannot be sorted by.
	 *
	 * @throws UnsupportedSortFieldException if the field is not in the white list or is not sortable
	 */
	private void validateSort(Sort sort) {
		SearchableField field = byName.get(sort.field());
		if (field == null || !field.isSortable()) {
			throw new UnsupportedSortFieldException(SORT_FIELD, sort.field());
		}
	}

	@Override
	public String toString() {
		return byName.values().toString();
	}

}

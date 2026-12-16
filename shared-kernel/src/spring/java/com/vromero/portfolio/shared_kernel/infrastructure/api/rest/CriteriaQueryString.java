package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.util.MultiValueMap;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

/**
 * Reads the criteria of a search from the parameters of its query string (ADR-0039):
 * <ul>
 * <li>A filter is {@code field[operator]=value} ({@link FilterParameter}). The values of a
 * repeated parameter are the values of its filter ({@code status[in]=A&status[in]=B}), and
 * {@code between} separates its two values by a comma. A comma in the value of any other operator is
 * part of the value.</li>
 * <li>A sort is {@code sort=field} or {@code sort=field,asc|desc}, ascending by default, repeated in
 * the order of the sorts.</li>
 * <li>{@code page} and {@code size} are received apart, by the controller, with their defaults.</li>
 * </ul>
 * Any other parameter, or one that breaks this syntax, is rejected with an
 * {@link InvalidQueryParameterException} that names it as it was sent. The rules of the criteria (the
 * number of values of an operator, the page, the size) are left to the domain.
 */
public final class CriteriaQueryString {

	static final String PAGE = "page";

	static final String SIZE = "size";

	static final String SORT = "sort";

	private static final String SEPARATOR = ",";

	private CriteriaQueryString() {
	}

	/**
	 * The criteria of the query string, with the given page and size.
	 *
	 * @param parameters every parameter of the query string, decoded and in order, as Spring MVC binds
	 * them to a {@code @RequestParam MultiValueMap}; {@code page} and {@code size} are ignored
	 * @throws InvalidQueryParameterException if a parameter breaks the syntax
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the criteria break a
	 * rule of the domain
	 */
	public static Criteria parse(MultiValueMap<String, String> parameters, int page, int size) {
		List<Filter> filters = new ArrayList<>();
		List<Sort> sorts = new ArrayList<>();
		for (Map.Entry<String, List<String>> parameter : parameters.entrySet()) {
			String name = parameter.getKey();
			if (SORT.equals(name)) {
				parameter.getValue().forEach(value -> sorts.add(sortOf(value)));
			}
			else if (!PAGE.equals(name) && !SIZE.equals(name)) {
				filters.add(filterOf(name, parameter.getValue()));
			}
		}
		return Criteria.of(filters, sorts, page, size);
	}

	private static Filter filterOf(String name, List<String> values) {
		FilterParameter parameter = FilterParameter.parse(name)
				.orElseThrow(() -> new InvalidQueryParameterException(name));
		List<String> filterValues = parameter.operator() == FilterOperator.BETWEEN
				? values.stream().flatMap(value -> Arrays.stream(value.split(SEPARATOR, -1))).toList()
				: values;
		return Filter.of(parameter.field(), parameter.operator(), filterValues);
	}

	private static Sort sortOf(String value) {
		String[] parts = value.split(SEPARATOR, -1);
		if (parts.length > 2 || parts[0].isEmpty()) {
			throw new InvalidQueryParameterException(SORT);
		}
		return Sort.of(parts[0], parts.length == 1 ? SortDirection.ASC : directionNamed(parts[1]));
	}

	private static SortDirection directionNamed(String name) {
		return Arrays.stream(SortDirection.values())
				.filter(direction -> direction.name().toLowerCase(Locale.ROOT).equals(name))
				.findFirst()
				.orElseThrow(() -> new InvalidQueryParameterException(SORT));
	}

}

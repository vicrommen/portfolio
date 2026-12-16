package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;

/**
 * Translates a {@link Criteria} into HQL through the white list of an aggregate (ADR-0062). Field
 * names and sort orders only reach the query through the white list, and every value is bound as a
 * parameter, never concatenated (ADR-0038).
 * <p>
 * The entity is searched with an alias, and its id is {@code <alias>.id}. Every filter must be met
 * (AND), and the id, ascending, is always the last sort, so that pages do not repeat or skip items (ADR-0063).
 */
public final class HqlSearch {

	/** Escape character of {@code like}, chosen because it is not special in HQL nor in SQL. */
	private static final char LIKE_ESCAPE = '!';

	private final String entity;
	private final String alias;
	private final Fields fields;

	private HqlSearch(String entity, String alias, Fields fields) {
		this.entity = Objects.requireNonNull(entity);
		this.alias = Objects.requireNonNull(alias);
		this.fields = Objects.requireNonNull(fields);
	}

	/** The search of an entity, for example {@code HqlSearch.of("OrderEntity", "o", whiteList)}. */
	public static HqlSearch of(String entity, String alias, Fields fields) {
		return new HqlSearch(entity, alias, fields);
	}

	/**
	 * The queries of the criteria, rejecting it if a filter or sort is not allowed by the white list,
	 * or if a value is not valid for its field. A rejected filter is reported in an
	 * {@link com.vromero.portfolio.shared_kernel.domain.criteria.InvalidFilterException}, which
	 * tells its field and operator.
	 */
	public HqlQuery translate(Criteria criteria) {
		Map<String, Object> parameters = new HashMap<>();
		String from = " from " + entity + " " + alias + where(criteria.filters(), parameters);
		String select = "select " + alias + from + orderBy(criteria.sorts());
		String count = "select count(" + alias + ")" + from;
		int firstResult = Math.multiplyExact(criteria.page(), criteria.size());
		return new HqlQuery(select, count, parameters, firstResult, criteria.size());
	}

	private String where(List<Filter> filters, Map<String, Object> parameters) {
		if (filters.isEmpty()) {
			return "";
		}
		List<String> conditions = new ArrayList<>();
		for (Filter filter : filters) {
			conditions.add(condition(filter, parameters));
		}
		return " where " + String.join(" and ", conditions);
	}

	private String condition(Filter filter, Map<String, Object> parameters) {
		Field field = fields.requireFilterable(filter);
		String path = field.isIgnoringCase() ? "lower(" + field.path() + ")" : field.path();
		List<Object> values = field.convert(filter).stream().map(value -> parameter(field, value)).toList();
		return switch (filter.operator()) {
			case EQ -> path + " = " + bind(values.getFirst(), parameters);
			case NE -> path + " <> " + bind(values.getFirst(), parameters);
			case GT -> path + " > " + bind(values.getFirst(), parameters);
			case GTE -> path + " >= " + bind(values.getFirst(), parameters);
			case LT -> path + " < " + bind(values.getFirst(), parameters);
			case LTE -> path + " <= " + bind(values.getFirst(), parameters);
			case CONTAINS -> path + " like " + bind(contains(field, values.getFirst()), parameters) + " escape '"
					+ LIKE_ESCAPE + "'";
			case IN -> path + " in (" + bind(values, parameters) + ")";
			case NIN -> path + " not in (" + bind(values, parameters) + ")";
			case BETWEEN -> path + " between " + bind(values.getFirst(), parameters) + " and "
					+ bind(values.getLast(), parameters);
		};
	}

	/** The value converted by the field, in lower case when the field ignores case. */
	private static Object parameter(Field field, Object converted) {
		if (field.isIgnoringCase() && converted instanceof String text) {
			return text.toLowerCase(Locale.ROOT);
		}
		return converted;
	}

	/** The pattern of {@code CONTAINS}: the text anywhere, with its own wildcards escaped. */
	private static String contains(Field field, Object value) {
		if (!(value instanceof String text)) {
			throw new IllegalStateException("CONTAINS on " + field + " needs a parser that returns text");
		}
		String escaped = text.replace(String.valueOf(LIKE_ESCAPE), "" + LIKE_ESCAPE + LIKE_ESCAPE)
				.replace("%", LIKE_ESCAPE + "%")
				.replace("_", LIKE_ESCAPE + "_");
		return "%" + escaped + "%";
	}

	/** Adds the value as a new parameter and returns its placeholder. */
	private static String bind(Object value, Map<String, Object> parameters) {
		String name = "p" + parameters.size();
		parameters.put(name, value);
		return ":" + name;
	}

	private String orderBy(List<Sort> sorts) {
		List<String> orders = new ArrayList<>();
		for (Sort sort : sorts) {
			Field field = fields.requireSortable(sort);
			String path = field.isIgnoringCase() ? "lower(" + field.path() + ")" : field.path();
			orders.add(path + " " + sort.direction().name().toLowerCase(Locale.ROOT));
		}
		orders.add(alias + ".id asc");
		return " order by " + String.join(", ", orders);
	}

}

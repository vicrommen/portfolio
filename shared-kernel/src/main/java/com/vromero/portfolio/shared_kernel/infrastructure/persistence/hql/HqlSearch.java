package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedFilter;

/**
 * Translates a {@link ValidatedCriteria} into HQL (ADR-0038). The criteria has already been accepted
 * by the white list of its search (ADR-0062), so every field it names is searchable; the field is
 * the attribute of the entity with the same name, as {@code <alias>.<field>}. Every value is bound as
 * a parameter, never concatenated.
 * <p>
 * The entity is searched with an alias, and its id is {@code <alias>.id}. Every filter must be met
 * (AND), and the id, ascending, is always the last sort, so that pages do not repeat or skip items
 * (ADR-0063). Constants of enums are bound by their name, as entities store enums as text.
 */
public final class HqlSearch {

	/** Escape character of {@code like}, chosen because it is not special in HQL nor in SQL. */
	private static final char LIKE_ESCAPE = '!';

	private final String entity;
	private final String alias;

	private HqlSearch(String entity, String alias) {
		this.entity = Objects.requireNonNull(entity);
		this.alias = Objects.requireNonNull(alias);
	}

	/** The search of an entity, for example {@code HqlSearch.of("OrderEntity", "o")}. */
	public static HqlSearch of(String entity, String alias) {
		return new HqlSearch(entity, alias);
	}

	/** The queries of the criteria. */
	public HqlQuery translate(ValidatedCriteria criteria) {
		Map<String, Object> parameters = new HashMap<>();
		String from = " from " + entity + " " + alias + where(criteria.filters(), parameters);
		String select = "select " + alias + from + orderBy(criteria.sorts());
		String count = "select count(" + alias + ")" + from;
		int firstResult = Math.multiplyExact(criteria.page(), criteria.size());
		return new HqlQuery(select, count, parameters, firstResult, criteria.size());
	}

	private String where(List<ValidatedFilter> filters, Map<String, Object> parameters) {
		if (filters.isEmpty()) {
			return "";
		}
		List<String> conditions = new ArrayList<>();
		for (ValidatedFilter filter : filters) {
			conditions.add(condition(filter, parameters));
		}
		return " where " + String.join(" and ", conditions);
	}

	private String condition(ValidatedFilter filter, Map<String, Object> parameters) {
		String path = filter.isIgnoringCase() ? "lower(" + path(filter.field()) + ")" : path(filter.field());
		List<Object> values = filter.values().stream().map(value -> parameter(filter, value)).toList();
		return switch (filter.operator()) {
			case EQ -> path + " = " + bind(values.getFirst(), parameters);
			case NE -> path + " <> " + bind(values.getFirst(), parameters);
			case GT -> path + " > " + bind(values.getFirst(), parameters);
			case GTE -> path + " >= " + bind(values.getFirst(), parameters);
			case LT -> path + " < " + bind(values.getFirst(), parameters);
			case LTE -> path + " <= " + bind(values.getFirst(), parameters);
			case CONTAINS -> path + " like " + bind(contains(filter, values.getFirst()), parameters) + " escape '"
					+ LIKE_ESCAPE + "'";
			case IN -> path + " in (" + bind(values, parameters) + ")";
			case NIN -> path + " not in (" + bind(values, parameters) + ")";
			case BETWEEN -> path + " between " + bind(values.getFirst(), parameters) + " and "
					+ bind(values.getLast(), parameters);
		};
	}

	/** The attribute of the entity with the name of the field. */
	private String path(String field) {
		return alias + "." + field;
	}

	/**
	 * The value to bind: the name of a constant of an enum, and text in lower case when the filter
	 * ignores case.
	 */
	private static Object parameter(ValidatedFilter filter, Object value) {
		Object bound = value instanceof Enum<?> constant ? constant.name() : value;
		if (filter.isIgnoringCase() && bound instanceof String text) {
			return text.toLowerCase(Locale.ROOT);
		}
		return bound;
	}

	/** The pattern of {@code CONTAINS}: the text anywhere, with its own wildcards escaped. */
	private static String contains(ValidatedFilter filter, Object value) {
		if (!(value instanceof String text)) {
			throw new IllegalStateException("CONTAINS on " + filter.field() + " needs a parser that returns text");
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
			orders.add(path(sort.field()) + " " + sort.direction().name().toLowerCase(Locale.ROOT));
		}
		orders.add(alias + ".id asc");
		return " order by " + String.join(", ", orders);
	}

}

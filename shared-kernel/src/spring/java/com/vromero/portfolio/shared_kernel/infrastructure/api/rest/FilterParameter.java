package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * The name of the query parameter of a filter of a search, such as {@code createdAt[lt]}: its field,
 * which is a name, and its operator in lowercase, in brackets. It is the only place that knows this
 * syntax, both to read a parameter ({@link CriteriaQueryString}) and to name a rejected filter as the
 * client sent it ({@link ApiExceptionHandler}).
 */
record FilterParameter(String field, FilterOperator operator) {

	private static final Pattern NAME = Pattern.compile("([A-Za-z][A-Za-z0-9]*)\\[([^\\[\\]]*)\\]");

	FilterParameter {
		Objects.requireNonNull(field, "field must not be null");
		Objects.requireNonNull(operator, "operator must not be null");
	}

	/** The filter named by the parameter, or empty if the name is not the one of a filter. */
	static Optional<FilterParameter> parse(String name) {
		Matcher matcher = NAME.matcher(name);
		if (!matcher.matches()) {
			return Optional.empty();
		}
		return Arrays.stream(FilterOperator.values())
				.filter(operator -> nameOf(operator).equals(matcher.group(2)))
				.findFirst()
				.map(operator -> new FilterParameter(matcher.group(1), operator));
	}

	/** The parameter as the query string writes it: {@code createdAt[lt]}. */
	String name() {
		return field + "[" + nameOf(operator) + "]";
	}

	private static String nameOf(FilterOperator operator) {
		return operator.name().toLowerCase(Locale.ROOT);
	}

}

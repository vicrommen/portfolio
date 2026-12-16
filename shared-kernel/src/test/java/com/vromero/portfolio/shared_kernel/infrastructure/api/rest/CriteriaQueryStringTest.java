package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.InvalidQueryParameterExceptionAssertions.assertRejectedAsInvalidFormat;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.CriteriaAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.FilterAssertions.assertRejectedAsWrongNumberOfValues;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

class CriteriaQueryStringTest {

	private static final int PAGE = 2;

	private static final int SIZE = 10;

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void readsTheCriteriaOfTheQueryString(String query, Criteria expected) {
		// Given the parameters of a query string
		MultiValueMap<String, String> parameters = parametersOf(query);

		// When they are read
		Criteria criteria = CriteriaQueryString.parse(parameters, PAGE, SIZE);

		// Then they are the expected criteria, with the given page and size
		assertEquals(expected, criteria);
	}

	static Stream<Arguments> readsTheCriteriaOfTheQueryString() {
		return Stream.of(
				reading(
						"no parameters",
						"",
						criteria(List.of(), List.of())),
				reading(
						"a filter with its operator",
						"status[eq]=CONFIRMED",
						criteria(List.of(Filter.of("status", FilterOperator.EQ, "CONFIRMED")), List.of())),
				reading(
						"every operator, in lowercase",
						"a[eq]=1&b[ne]=1&c[gt]=1&d[gte]=1&e[lt]=1&f[lte]=1&g[contains]=1&h[in]=1&i[nin]=1",
						criteria(List.of(
								Filter.of("a", FilterOperator.EQ, "1"),
								Filter.of("b", FilterOperator.NE, "1"),
								Filter.of("c", FilterOperator.GT, "1"),
								Filter.of("d", FilterOperator.GTE, "1"),
								Filter.of("e", FilterOperator.LT, "1"),
								Filter.of("f", FilterOperator.LTE, "1"),
								Filter.of("g", FilterOperator.CONTAINS, "1"),
								Filter.of("h", FilterOperator.IN, "1"),
								Filter.of("i", FilterOperator.NIN, "1")), List.of())),
				reading(
						"the values of a repeated parameter, in order",
						"status[in]=CONFIRMED&status[in]=CANCELLED",
						criteria(List.of(Filter.of("status", FilterOperator.IN, List.of("CONFIRMED", "CANCELLED"))),
								List.of())),
				reading(
						"the two values of between, separated by a comma",
						"createdAt[between]=2026-01-01T00:00:00Z,2026-02-01T00:00:00Z",
						criteria(List.of(Filter.of("createdAt", FilterOperator.BETWEEN,
								List.of("2026-01-01T00:00:00Z", "2026-02-01T00:00:00Z"))), List.of())),
				reading(
						"a comma in the value of another operator, as part of the value",
						"name[eq]=Smith, John",
						criteria(List.of(Filter.of("name", FilterOperator.EQ, "Smith, John")), List.of())),
				reading(
						"several filters, also on the same field, in order",
						"createdAt[gt]=2026-01-01T00:00:00Z&status[eq]=CONFIRMED&createdAt[lt]=2026-02-01T00:00:00Z",
						criteria(List.of(
								Filter.of("createdAt", FilterOperator.GT, "2026-01-01T00:00:00Z"),
								Filter.of("status", FilterOperator.EQ, "CONFIRMED"),
								Filter.of("createdAt", FilterOperator.LT, "2026-02-01T00:00:00Z")), List.of())),
				reading(
						"a sort, ascending by default",
						"sort=createdAt",
						criteria(List.of(), List.of(Sort.of("createdAt", SortDirection.ASC)))),
				reading(
						"a sort with its direction",
						"sort=createdAt,desc",
						criteria(List.of(), List.of(Sort.of("createdAt", SortDirection.DESC)))),
				reading(
						"several sorts, in order",
						"sort=status,asc&sort=createdAt,desc",
						criteria(List.of(), List.of(Sort.of("status", SortDirection.ASC),
								Sort.of("createdAt", SortDirection.DESC)))),
				reading(
						"the page and the size, which are received apart",
						"page=7&size=50",
						criteria(List.of(), List.of())));
	}

	@Test
	void letsTheDomainRejectAFilterWithTheWrongNumberOfValues() {
		// Given a filter between a single value
		MultiValueMap<String, String> parameters = parametersOf("createdAt[between]=2026-01-01T00:00:00Z");

		// When it is read
		// Then the domain rejects it, not the syntax
		assertRejectedAsWrongNumberOfValues("createdAt", FilterOperator.BETWEEN, "2", 1,
				() -> CriteriaQueryString.parse(parameters, PAGE, SIZE));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource
	void rejectsASyntaxErrorNamingTheParameterAsItWasSent(String query, String expectedParameter) {
		// Given the parameters of a query string with a syntax error
		MultiValueMap<String, String> parameters = parametersOf(query);

		// When they are read
		// Then the parameter is rejected as of an invalid format
		assertRejectedAsInvalidFormat(expectedParameter, () -> CriteriaQueryString.parse(parameters, PAGE, SIZE));
	}

	static Stream<Arguments> rejectsASyntaxErrorNamingTheParameterAsItWasSent() {
		return Stream.of(
				rejecting("a filter without operator", "status=CONFIRMED", "status"),
				rejecting("an unknown parameter", "color=red", "color"),
				rejecting("an unknown operator", "status[like]=CONFIRMED", "status[like]"),
				rejecting("an operator in capitals", "status[EQ]=CONFIRMED", "status[EQ]"),
				rejecting("an empty operator", "status[]=CONFIRMED", "status[]"),
				rejecting("a filter without field", "[eq]=CONFIRMED", "[eq]"),
				rejecting("a field that is not a name", "sta tus[eq]=CONFIRMED", "sta tus[eq]"),
				rejecting("text after the operator", "status[eq]x=CONFIRMED", "status[eq]x"),
				rejecting("two operators", "status[eq][ne]=CONFIRMED", "status[eq][ne]"),
				rejecting("a sort direction that is neither asc nor desc", "sort=createdAt,up", "sort"),
				rejecting("a sort direction in capitals", "sort=createdAt,DESC", "sort"),
				rejecting("a sort with more than a field and a direction", "sort=createdAt,desc,asc", "sort"),
				rejecting("a sort without a field", "sort=,desc", "sort"),
				rejecting("an empty sort", "sort=", "sort"));
	}

	private static Arguments reading(String scenario, String query, Criteria expected) {
		return arguments(named(scenario, query), expected);
	}

	private static Arguments rejecting(String scenario, String query, String expectedParameter) {
		return arguments(named(scenario, query), expectedParameter);
	}

	private static Criteria criteria(List<Filter> filters, List<Sort> sorts) {
		return Criteria.of(filters, sorts, PAGE, SIZE);
	}

	/** The parameters of the query string, decoded and in order, as Spring MVC gives them. */
	private static MultiValueMap<String, String> parametersOf(String query) {
		MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
		if (!query.isEmpty()) {
			for (String pair : query.split("&")) {
				int equals = pair.indexOf('=');
				parameters.add(pair.substring(0, equals), pair.substring(equals + 1));
			}
		}
		return parameters;
	}

}

package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.FieldsAssertions.assertRejectedAsUnknownFilterField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.FieldsAssertions.assertRejectedAsUnsupportedOperator;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.FieldsAssertions.assertRejectedAsUnsupportedSortField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.ValueParserAssertions.assertRejectedAsMalformedInstant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.hql.FieldsMother;

class HqlSearchTest {

	private static final String JANUARY = "2026-01-01T00:00:00Z";
	private static final String FEBRUARY = "2026-02-01T00:00:00Z";

	private final HqlSearch search = HqlSearch.of("OrderEntity", "o", FieldsMother.whiteList());

	@Test
	void searchesEverythingSortedByIdWithoutFiltersNorSorts() {
		// Given a criteria without filters nor sorts
		Criteria criteria = criteria(List.of(), List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then it selects every entity, sorted by id, and counts them all
		assertThat(query.select()).isEqualTo("select o from OrderEntity o order by o.id asc");
		assertThat(query.count()).isEqualTo("select count(o) from OrderEntity o");
		assertThat(query.parameters()).isEmpty();
	}

	@ParameterizedTest
	@CsvSource({ "GT, >", "GTE, >=", "LT, <", "LTE, <=" })
	void bindsTheConvertedValueOfAComparison(FilterOperator operator, String symbol) {
		// Given a filter that compares a field with a value
		Criteria criteria = criteria(List.of(Filter.of("createdAt", operator, JANUARY)), List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then the value is converted by its field and bound as a parameter
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.createdAt " + symbol
				+ " :p0 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", Instant.parse(JANUARY)));
	}

	@ParameterizedTest
	@CsvSource({ "EQ, =", "NE, <>" })
	void bindsTheValueOfAnEquality(FilterOperator operator, String symbol) {
		// Given a filter on equality
		Criteria criteria = criteria(List.of(Filter.of("status", operator, "PENDING")), List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then the value is bound as a parameter
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.status " + symbol
				+ " :p0 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", "PENDING"));
	}

	@ParameterizedTest
	@CsvSource({ "IN, in", "NIN, not in" })
	void bindsTheValuesOfAListAsASingleParameter(FilterOperator operator, String keyword) {
		// Given a filter on a list of values
		Criteria criteria = criteria(List.of(Filter.of("status", operator, List.of("PENDING", "CONFIRMED"))),
				List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then the values are bound as a single list parameter
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.status " + keyword
				+ " (:p0) order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", List.of("PENDING", "CONFIRMED")));
	}

	@Test
	void bindsBothValuesOfABetween() {
		// Given a filter between two values
		Criteria criteria = criteria(List.of(Filter.of("createdAt", FilterOperator.BETWEEN, List.of(JANUARY, FEBRUARY))),
				List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then each value is bound as its own parameter
		assertThat(query.select()).isEqualTo(
				"select o from OrderEntity o where o.createdAt between :p0 and :p1 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", Instant.parse(JANUARY), "p1", Instant.parse(FEBRUARY)));
	}

	@Test
	void comparesInLowerCaseAFieldThatIgnoresCase() {
		// Given a filter on equality on a field that ignores case
		Criteria criteria = criteria(List.of(Filter.of("name", FilterOperator.EQ, "Ana")), List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then both the field and the value are compared in lower case
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where lower(o.name) = :p0 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", "ana"));
	}

	@Test
	void searchesTheTextOfAContainsAnywhereWithItsWildcardsEscaped() {
		// Given a filter that contains a text with wildcards and the escape character
		Criteria criteria = criteria(List.of(Filter.of("name", FilterOperator.CONTAINS, "50%_off!")), List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then the text is searched anywhere, with its wildcards taken literally
		assertThat(query.select()).isEqualTo(
				"select o from OrderEntity o where lower(o.name) like :p0 escape '!' order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", "%50!%!_off!!%"));
	}

	@Test
	void rejectsAContainsOnAFieldWhoseValuesAreNotText() {
		// Given a white list whose field supports contains but reads its values as instants
		Field field = Field.filterable("createdAt", "o.createdAt", (name, text) -> Instant.parse(text),
				FilterOperator.CONTAINS);
		HqlSearch searchWithoutText = HqlSearch.of("OrderEntity", "o", Fields.of(field));
		Criteria criteria = criteria(List.of(Filter.of("createdAt", FilterOperator.CONTAINS, JANUARY)), List.of());

		// When it is translated
		// Then it is rejected, since the white list is wrongly declared
		assertThatIllegalStateException().isThrownBy(() -> searchWithoutText.translate(criteria));
	}

	@Test
	void joinsEveryFilterWithAndAndBindsTheSameParametersInBothQueries() {
		// Given a criteria with two filters
		Criteria criteria = criteria(
				List.of(Filter.of("status", FilterOperator.EQ, "PENDING"), Filter.of("createdAt", FilterOperator.GT, JANUARY)),
				List.of());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then every filter must be met, in the page and in the total
		String where = " where o.status = :p0 and o.createdAt > :p1";
		assertThat(query.select()).isEqualTo("select o from OrderEntity o" + where + " order by o.id asc");
		assertThat(query.count()).isEqualTo("select count(o) from OrderEntity o" + where);
		assertThat(query.parameters()).isEqualTo(Map.of("p0", "PENDING", "p1", Instant.parse(JANUARY)));
	}

	@Test
	void sortsByTheSortsInOrderAndThenById() {
		// Given a criteria sorted by a field, newest first
		Criteria criteria = criteria(List.of(), List.of(Sort.of("createdAt", SortDirection.DESC)));

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then the page is sorted by it and then by id, and the total is not sorted
		assertThat(query.select()).isEqualTo("select o from OrderEntity o order by o.createdAt desc, o.id asc");
		assertThat(query.count()).isEqualTo("select count(o) from OrderEntity o");
	}

	@Test
	void returnsTheRangeOfThePage() {
		// Given the third page of a criteria
		Criteria criteria = Criteria.of(List.of(), List.of(), 2, CriteriaMother.size());

		// When it is translated
		HqlQuery query = search.translate(criteria);

		// Then the range starts after the first two pages and has the size of a page
		assertThat(query.firstResult()).isEqualTo(2 * CriteriaMother.size());
		assertThat(query.maxResults()).isEqualTo(CriteriaMother.size());
	}

	@Test
	void rejectsAFilterThatIsNotInTheWhiteList() {
		// Given a filter on a field that is not in the white list
		Criteria criteria = criteria(List.of(Filter.of("password", FilterOperator.EQ, "secret")), List.of());

		// When it is translated
		// Then it is rejected in that filter, as unknown
		assertRejectedInFilter("password", FilterOperator.EQ,
				cause -> assertRejectedAsUnknownFilterField("password", cause), () -> search.translate(criteria));
	}

	@Test
	void rejectsAFilterWithAnOperatorItsFieldDoesNotSupport() {
		// Given a filter on a field of the white list, with an operator it does not support
		Criteria criteria = criteria(List.of(Filter.of("status", FilterOperator.GT, "PENDING")), List.of());

		// When it is translated
		// Then it is rejected in that filter, as unsupported
		assertRejectedInFilter("status", FilterOperator.GT,
				cause -> assertRejectedAsUnsupportedOperator("[EQ, NE, IN, NIN]", FilterOperator.GT, cause),
				() -> search.translate(criteria));
	}

	@Test
	void rejectsAValueThatIsNotValidForItsField() {
		// Given a valid filter and a filter whose value is not valid for its field
		Criteria criteria = criteria(List.of(Filter.of("createdAt", FilterOperator.GTE, JANUARY),
				Filter.of("createdAt", FilterOperator.LT, "yesterday")), List.of());

		// When it is translated
		// Then it is rejected in the filter of that value, as its field rejects it
		assertRejectedInFilter("createdAt", FilterOperator.LT,
				cause -> assertRejectedAsMalformedInstant("createdAt", "yesterday", cause),
				() -> search.translate(criteria));
	}

	@Test
	void rejectsASortThatIsNotInTheWhiteList() {
		// Given a sort on a field that is not in the white list
		Criteria criteria = criteria(List.of(), List.of(Sort.of("password", SortDirection.ASC)));

		// When it is translated
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField("password", () -> search.translate(criteria));
	}

	private static Criteria criteria(List<Filter> filters, List<Sort> sorts) {
		return Criteria.of(filters, sorts, 0, CriteriaMother.size());
	}

}

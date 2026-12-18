package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.FilterMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SearchableFieldsMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.SortMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.ValidatedCriteriaMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.hql.HqlCriteriaTranslatorMother;

class HqlCriteriaTranslatorTest {

	private final HqlCriteriaTranslator translator = HqlCriteriaTranslatorMother.withoutMapping();

	@Test
	void searchesEverythingSortedByIdWithoutFiltersNorSorts() {
		// Given a criteria without filters nor sorts
		ValidatedCriteria criteria = ValidatedCriteriaMother.withoutFiltersNorSorts();

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then it selects every entity, sorted by id, and counts them all
		assertThat(query.select()).isEqualTo("select o from OrderEntity o order by o.id asc");
		assertThat(query.count()).isEqualTo("select count(o) from OrderEntity o");
		assertThat(query.parameters()).isEmpty();
	}

	@ParameterizedTest
	@CsvSource({ "GT, >", "GTE, >=", "LT, <", "LTE, <=" })
	void bindsTheConvertedValueOfAComparison(FilterOperator operator, String symbol) {
		// Given a filter that compares a field with a value
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.onCreationInstant(operator));

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then the attribute with the name of the field is compared with the converted value, bound as a
		// parameter
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.createdAt " + symbol
				+ " :p0 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", Instant.parse(FilterMother.from())));
	}

	@ParameterizedTest
	@CsvSource({ "EQ, =", "NE, <>" })
	void bindsTheValueOfAnEquality(FilterOperator operator, String symbol) {
		// Given a filter on equality
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.onStatus(operator));

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then the value is bound as a parameter
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.status " + symbol
				+ " :p0 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", FilterMother.value()));
	}

	@ParameterizedTest
	@CsvSource({ "IN, in", "NIN, not in" })
	void bindsTheValuesOfAListAsASingleParameter(FilterOperator operator, String keyword) {
		// Given a filter on a list of values
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.onTwoStatuses(operator));

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then the values are bound as a single list parameter
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.status " + keyword
				+ " (:p0) order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", FilterMother.twoValues()));
	}

	@Test
	void bindsBothValuesOfABetween() {
		// Given a filter between two values
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.between());

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then each value is bound as its own parameter
		assertThat(query.select()).isEqualTo(
				"select o from OrderEntity o where o.createdAt between :p0 and :p1 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(
				Map.of("p0", Instant.parse(FilterMother.from()), "p1", Instant.parse(FilterMother.to())));
	}

	@Test
	void bindsTheNameOfAConstantOfAnEnum() {
		// Given a filter on a field whose values are constants of an enum
		ValidatedCriteria criteria = ValidatedCriteriaMother.acceptedBy(SearchableFieldsMother.withDirection(),
				FilterMother.directionEqualTo());

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then the name of the constant is bound, as entities store enums as text
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.direction = :p0 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", "DESC"));
	}

	@Test
	void comparesInLowerCaseAFieldThatIgnoresCase() {
		// Given a filter on equality on a field that ignores case
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.nameEqualTo());

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then both the field and the value are compared in lower case
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where lower(o.name) = :p0 order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", "ana"));
	}

	@Test
	void searchesTheTextOfAContainsAnywhereWithItsWildcardsEscaped() {
		// Given a filter that contains a text with wildcards and the escape character
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.nameContainingWildcards());

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then the text is searched anywhere, with its wildcards taken literally
		assertThat(query.select()).isEqualTo(
				"select o from OrderEntity o where lower(o.name) like :p0 escape '!' order by o.id asc");
		assertThat(query.parameters()).isEqualTo(Map.of("p0", "%50!%!_off!!%"));
	}

	@Test
	void rejectsAContainsOnAFieldWhoseValuesAreNotText() {
		// Given a criteria accepted by a white list whose field supports contains but reads its values as
		// instants
		ValidatedCriteria criteria = ValidatedCriteriaMother.acceptedBy(SearchableFieldsMother.withContainsOnInstants(),
				FilterMother.creationInstantContaining());

		// When it is translated
		// Then it is rejected, since the white list is wrongly declared
		assertThatIllegalStateException().isThrownBy(() -> translator.translate(criteria));
	}

	@Test
	void joinsEveryFilterWithAndAndBindsTheSameParametersInBothQueries() {
		// Given a criteria with two filters
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.onStatus(FilterOperator.EQ),
				FilterMother.onCreationInstant(FilterOperator.GT));

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then every filter must be met, in the page and in the total
		String where = " where o.status = :p0 and o.createdAt > :p1";
		assertThat(query.select()).isEqualTo("select o from OrderEntity o" + where + " order by o.id asc");
		assertThat(query.count()).isEqualTo("select count(o) from OrderEntity o" + where);
		assertThat(query.parameters()).isEqualTo(
				Map.of("p0", FilterMother.value(), "p1", Instant.parse(FilterMother.from())));
	}

	@Test
	void sortsByTheSortsInOrderAndThenById() {
		// Given a criteria sorted by a field, newest first
		ValidatedCriteria criteria = ValidatedCriteriaMother.withSorts(SortMother.newestFirst());

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then the page is sorted by it and then by id, and the total is not sorted
		assertThat(query.select()).isEqualTo("select o from OrderEntity o order by o.createdAt desc, o.id asc");
		assertThat(query.count()).isEqualTo("select count(o) from OrderEntity o");
	}

	@Test
	void returnsTheRangeOfThePage() {
		// Given the third page of a criteria
		ValidatedCriteria criteria = ValidatedCriteriaMother.page(2);

		// When it is translated
		HqlQuery query = translator.translate(criteria);

		// Then the range starts after the first two pages and has the size of a page
		assertThat(query.firstResult()).isEqualTo(2 * CriteriaMother.size());
		assertThat(query.maxResults()).isEqualTo(CriteriaMother.size());
	}

	@Test
	void filtersByTheAttributeAFieldIsMappedTo() {
		// Given a translator whose entity stores the creation instant in an attribute with another name
		HqlCriteriaTranslator mapped = HqlCriteriaTranslatorMother.withCreatedAtAsCreationMoment();
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.onCreationInstant(FilterOperator.GT));

		// When a filter on the creation instant is translated
		HqlQuery query = mapped.translate(criteria);

		// Then it is applied to the attribute the field is mapped to
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.creationMoment > :p0 order by o.id asc");
	}

	@Test
	void sortsByTheAttributeAFieldIsMappedTo() {
		// Given a translator whose entity stores the creation instant in an attribute with another name
		HqlCriteriaTranslator mapped = HqlCriteriaTranslatorMother.withCreatedAtAsCreationMoment();
		ValidatedCriteria criteria = ValidatedCriteriaMother.withSorts(SortMother.newestFirst());

		// When a sort on the creation instant is translated
		HqlQuery query = mapped.translate(criteria);

		// Then the page is sorted by the attribute the field is mapped to
		assertThat(query.select()).isEqualTo("select o from OrderEntity o order by o.creationMoment desc, o.id asc");
	}

	@Test
	void keepsTheNameOfAFieldThatIsNotMapped() {
		// Given a translator that only maps the creation instant
		HqlCriteriaTranslator mapped = HqlCriteriaTranslatorMother.withCreatedAtAsCreationMoment();
		ValidatedCriteria criteria = ValidatedCriteriaMother.withFilters(FilterMother.onStatus(FilterOperator.EQ));

		// When a filter on the status is translated
		HqlQuery query = mapped.translate(criteria);

		// Then it is applied to the attribute with the name of the field
		assertThat(query.select()).isEqualTo("select o from OrderEntity o where o.status = :p0 order by o.id asc");
	}

}

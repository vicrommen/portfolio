package com.vromero.portfolio.catalog_service.product.application.search;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnknownFilterField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedOperator;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedSortField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedFilterAssertions.assertValidatedFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.utils.assertions.product.DescriptionAssertions;
import com.vromero.portfolio.catalog_service.utils.assertions.product.ProductIdAssertions;
import com.vromero.portfolio.catalog_service.utils.assertions.product.ProductNameAssertions;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.search.ProductFilterMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.search.ProductSortMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;

class SearchProductsWhiteListTest {

	@ParameterizedTest
	@MethodSource("acceptedFilters")
	void acceptsAFilterWithItsValuesConverted(Filter filter, List<?> values, boolean ignoringCase) {
		// Given a search with a filter that the white list accepts
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the products
		ValidatedCriteria validated = criteria.validate(SearchProductsWhiteList.instance());

		// Then its values have the type of the field
		assertValidatedFrom(filter, values, ignoringCase, validated.filters().getFirst());
	}

	private static Stream<Arguments> acceptedFilters() {
		UUID id = ProductIdMother.validValue();
		String text = ProductNameMother.validValue();
		String description = DescriptionMother.validValue();
		List<Instant> moments = List.of(InstantMother.past(), InstantMother.future());
		return Stream.of(
				argumentSet("id", ProductFilterMother.byId(FilterOperator.EQ, id), List.of(id), false),
				argumentSet("part of a name, ignoring case",
						ProductFilterMother.byNames(FilterOperator.CONTAINS, List.of(text)), List.of(text), true),
				argumentSet("part of a description, ignoring case",
						ProductFilterMother.byDescription(FilterOperator.CONTAINS, description), List.of(description),
						true),
				argumentSet("price range that starts at zero",
						ProductFilterMother.byPriceAmounts(FilterOperator.BETWEEN, List.of("0", "12.50")),
						List.of(new BigDecimal("0"), new BigDecimal("12.50")), false),
				argumentSet("currencies",
						ProductFilterMother.byPriceCurrencies(FilterOperator.IN, List.of("EUR", "JPY")),
						List.of("EUR", "JPY"), false),
				argumentSet("status",
						ProductFilterMother.byStatuses(FilterOperator.EQ, List.of(ProductStatus.AVAILABLE)),
						List.of(ProductStatus.AVAILABLE), false),
				argumentSet("creation range that ends in the future",
						ProductFilterMother.byCreationMoments(FilterOperator.BETWEEN, moments), moments, false),
				argumentSet("update range that ends in the future",
						ProductFilterMother.byUpdateMoments(FilterOperator.BETWEEN, moments), moments, false));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void rejectsAnInvalidValue(Filter filter, Consumer<ThrowingCallable> causeAssertion) {
		// Given a search with a value that its field does not accept
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the products
		// Then it is rejected in that filter, with the reason of the value
		assertRejectedInFilter(filter.field(), filter.operator(), causeAssertion,
				() -> criteria.validate(SearchProductsWhiteList.instance()));
	}

	private static Stream<Arguments> invalidValues() {
		UUID nonVersion4 = ProductIdMother.nonVersion4Value();
		return Stream.of(
				argumentSet("id that is not version 4", ProductFilterMother.byId(FilterOperator.EQ, nonVersion4),
						rejection(cause -> ProductIdAssertions.assertRejectedAsNotVersion4(nonVersion4, cause))),
				argumentSet("blank name",
						ProductFilterMother.byNames(FilterOperator.CONTAINS, List.of(ProductNameMother.blankValue())),
						rejection(ProductNameAssertions::assertRejectedAsBlank)),
				argumentSet("blank description",
						ProductFilterMother.byDescription(FilterOperator.CONTAINS, DescriptionMother.blankValue()),
						rejection(DescriptionAssertions::assertRejectedAsBlank)),
				argumentSet("amount that is not a decimal",
						ProductFilterMother.byPriceAmounts(FilterOperator.LT, List.of("cheap")),
						rejection(cause -> ValueParserAssertions.assertRejectedAsMalformedDecimal("priceAmount",
								"cheap", cause))),
				argumentSet("unknown currency",
						ProductFilterMother.byPriceCurrencies(FilterOperator.EQ, List.of("ZZZ")),
						rejection(cause -> ValueParserAssertions.assertRejectedAsInvalidCurrency("priceCurrency",
								"ZZZ", cause))));
	}

	/** Gives a lambda its type, which the arguments of a test do not have. */
	private static Consumer<ThrowingCallable> rejection(Consumer<ThrowingCallable> causeAssertion) {
		return causeAssertion;
	}

	@ParameterizedTest
	@MethodSource("unsupportedOperators")
	void rejectsAnOperatorTheFieldDoesNotSupport(Filter filter, String supported) {
		// Given a search with an operator that its field does not support
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the products
		// Then it is rejected in that filter, with the operators the field supports
		assertRejectedInFilter(filter.field(), filter.operator(),
				cause -> assertRejectedAsUnsupportedOperator(supported, filter.operator(), cause),
				() -> criteria.validate(SearchProductsWhiteList.instance()));
	}

	private static Stream<Arguments> unsupportedOperators() {
		List<Instant> moment = List.of(InstantMother.past());
		return Stream.of(
				argumentSet("id", ProductFilterMother.byId(FilterOperator.NE, ProductIdMother.validValue()),
						"[EQ, IN]"),
				argumentSet("name",
						ProductFilterMother.byNames(FilterOperator.IN, List.of(ProductNameMother.validValue())),
						"[EQ, CONTAINS]"),
				argumentSet("description",
						ProductFilterMother.byDescription(FilterOperator.EQ, DescriptionMother.validValue()),
						"[CONTAINS]"),
				argumentSet("price amount", ProductFilterMother.byPriceAmounts(FilterOperator.IN, List.of("12.50")),
						"[EQ, GT, GTE, LT, LTE, BETWEEN]"),
				argumentSet("price currency",
						ProductFilterMother.byPriceCurrencies(FilterOperator.NE, List.of("EUR")), "[EQ, IN]"),
				argumentSet("status",
						ProductFilterMother.byStatuses(FilterOperator.NE, List.of(ProductStatus.AVAILABLE)),
						"[EQ, IN]"),
				argumentSet("creation moment", ProductFilterMother.byCreationMoments(FilterOperator.EQ, moment),
						"[GT, GTE, LT, LTE, BETWEEN]"),
				argumentSet("update moment", ProductFilterMother.byUpdateMoments(FilterOperator.EQ, moment),
						"[GT, GTE, LT, LTE, BETWEEN]"));
	}

	@ParameterizedTest
	@MethodSource("supportedSorts")
	void acceptsSortingByTheSortableFields(Sort sort) {
		// Given a search sorted by a field that can be sorted by
		Criteria criteria = CriteriaMother.withSorts(sort);

		// When it is validated against the white list of the products
		ValidatedCriteria validated = criteria.validate(SearchProductsWhiteList.instance());

		// Then it keeps the sort
		assertThat(validated.sorts()).isEqualTo(criteria.sorts());
	}

	private static Stream<Sort> supportedSorts() {
		return Stream.of(ProductSortMother.byName(), ProductSortMother.cheapestFirst(),
				ProductSortMother.newestFirst(), ProductSortMother.lastUpdatedFirst());
	}

	@ParameterizedTest
	@MethodSource("unsupportedSorts")
	void rejectsSortingByTheOtherFields(Sort sort) {
		// Given a search sorted by a field that cannot be sorted by
		Criteria criteria = CriteriaMother.withSorts(sort);

		// When it is validated against the white list of the products
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField(sort.field(),
				() -> criteria.validate(SearchProductsWhiteList.instance()));
	}

	private static Stream<Sort> unsupportedSorts() {
		return Stream.of(ProductSortMother.byId(), ProductSortMother.byDescription(),
				ProductSortMother.byPriceCurrency(), ProductSortMother.byStatus());
	}

	@Test
	void rejectsAPartOfTheProductThatIsNotSearchable() {
		// Given a search by a part of the product that is not in the white list
		Filter filter = ProductFilterMother.byNonSearchableField();
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the products
		// Then it is rejected in that filter, as unknown
		assertRejectedInFilter(filter.field(), filter.operator(),
				cause -> assertRejectedAsUnknownFilterField(filter.field(), cause),
				() -> criteria.validate(SearchProductsWhiteList.instance()));
	}

}

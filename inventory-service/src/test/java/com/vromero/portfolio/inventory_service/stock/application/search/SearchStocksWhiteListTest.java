package com.vromero.portfolio.inventory_service.stock.application.search;

import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.InvalidFilterExceptionAssertions.assertRejectedInFilter;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnknownFilterField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedOperator;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.SearchableFieldsAssertions.assertRejectedAsUnsupportedSortField;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValidatedFilterAssertions.assertValidatedFrom;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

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

import com.vromero.portfolio.inventory_service.utils.assertions.stock.ProductIdAssertions;
import com.vromero.portfolio.inventory_service.utils.assertions.stock.ProductNameAssertions;
import com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockFilterMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.search.StockSortMother;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Sort;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.criteria.CriteriaMother;

class SearchStocksWhiteListTest {

	@ParameterizedTest
	@MethodSource("acceptedFilters")
	void acceptsAFilterWithItsValuesConverted(Filter filter, List<?> values, boolean ignoringCase) {
		// Given a search with a filter that the white list accepts
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the stocks
		ValidatedCriteria validated = criteria.validate(SearchStocksWhiteList.instance());

		// Then its values have the type of the field
		assertValidatedFrom(filter, values, ignoringCase, validated.filters().getFirst());
	}

	private static Stream<Arguments> acceptedFilters() {
		UUID productId = ProductIdMother.validValue();
		String text = ProductNameMother.validValue();
		List<Integer> units = List.of(QuantityMother.zero(), QuantityMother.random().value());
		List<Instant> moments = List.of(InstantMother.past(), InstantMother.future());
		return Stream.of(
				argumentSet("product id", StockFilterMother.byProductId(FilterOperator.EQ, productId),
						List.of(productId), false),
				argumentSet("part of a product name, ignoring case",
						StockFilterMother.byProductNames(FilterOperator.CONTAINS, List.of(text)), List.of(text), true),
				argumentSet("quantity range", StockFilterMother.byQuantities(FilterOperator.BETWEEN, units), units,
						false),
				argumentSet("creation range that ends in the future",
						StockFilterMother.byCreationMoments(FilterOperator.BETWEEN, moments), moments, false),
				argumentSet("update range that ends in the future",
						StockFilterMother.byUpdateMoments(FilterOperator.BETWEEN, moments), moments, false));
	}

	@ParameterizedTest
	@MethodSource("invalidValues")
	void rejectsAValueTheValueObjectDoesNotAccept(Filter filter, Consumer<ThrowingCallable> causeAssertion) {
		// Given a search with a value that the value object of the field does not accept
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the stocks
		// Then it is rejected in that filter, as the value object rejects it
		assertRejectedInFilter(filter.field(), filter.operator(), causeAssertion,
				() -> criteria.validate(SearchStocksWhiteList.instance()));
	}

	private static Stream<Arguments> invalidValues() {
		UUID nonVersion4 = ProductIdMother.nonVersion4Value();
		int negative = QuantityMother.negativeValue();
		return Stream.of(
				argumentSet("product id that is not version 4",
						StockFilterMother.byProductId(FilterOperator.EQ, nonVersion4),
						rejection(cause -> ProductIdAssertions.assertRejectedAsNotVersion4(nonVersion4, cause))),
				argumentSet("blank product name",
						StockFilterMother.byProductNames(FilterOperator.CONTAINS, List.of(ProductNameMother.blankValue())),
						rejection(ProductNameAssertions::assertRejectedAsBlank)),
				argumentSet("negative quantity",
						StockFilterMother.byQuantities(FilterOperator.LT, List.of(negative)),
						rejection(cause -> QuantityAssertions.assertRejectedAsNegative(negative, cause))));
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

		// When it is validated against the white list of the stocks
		// Then it is rejected in that filter, with the operators the field supports
		assertRejectedInFilter(filter.field(), filter.operator(),
				cause -> assertRejectedAsUnsupportedOperator(supported, filter.operator(), cause),
				() -> criteria.validate(SearchStocksWhiteList.instance()));
	}

	private static Stream<Arguments> unsupportedOperators() {
		List<Instant> moment = List.of(InstantMother.past());
		return Stream.of(
				argumentSet("product id", StockFilterMother.byProductId(FilterOperator.NE, ProductIdMother.validValue()),
						"[EQ, IN]"),
				argumentSet("product name",
						StockFilterMother.byProductNames(FilterOperator.IN, List.of(ProductNameMother.validValue())),
						"[EQ, CONTAINS]"),
				argumentSet("quantity",
						StockFilterMother.byQuantities(FilterOperator.IN, List.of(QuantityMother.zero())),
						"[EQ, GT, GTE, LT, LTE, BETWEEN]"),
				argumentSet("creation moment", StockFilterMother.byCreationMoments(FilterOperator.EQ, moment),
						"[GT, GTE, LT, LTE, BETWEEN]"),
				argumentSet("update moment", StockFilterMother.byUpdateMoments(FilterOperator.EQ, moment),
						"[GT, GTE, LT, LTE, BETWEEN]"));
	}

	@ParameterizedTest
	@MethodSource("supportedSorts")
	void acceptsSortingByTheSortableFields(Sort sort) {
		// Given a search sorted by a field that can be sorted by
		Criteria criteria = CriteriaMother.withSorts(sort);

		// When it is validated against the white list of the stocks
		ValidatedCriteria validated = criteria.validate(SearchStocksWhiteList.instance());

		// Then it keeps the sort
		assertThat(validated.sorts()).isEqualTo(criteria.sorts());
	}

	private static Stream<Sort> supportedSorts() {
		return Stream.of(StockSortMother.byProductName(), StockSortMother.fewestUnitsFirst(),
				StockSortMother.newestFirst(), StockSortMother.lastUpdatedFirst());
	}

	@Test
	void rejectsSortingByTheProductId() {
		// Given a search sorted by product id, which cannot be sorted by
		Sort sort = StockSortMother.byProductId();
		Criteria criteria = CriteriaMother.withSorts(sort);

		// When it is validated against the white list of the stocks
		// Then it is rejected as unsupported
		assertRejectedAsUnsupportedSortField(sort.field(), () -> criteria.validate(SearchStocksWhiteList.instance()));
	}

	@Test
	void rejectsAPartOfTheStockThatIsNotSearchable() {
		// Given a search by a part of the stock that is not in the white list
		Filter filter = StockFilterMother.byNonSearchableField();
		Criteria criteria = CriteriaMother.withFilters(filter);

		// When it is validated against the white list of the stocks
		// Then it is rejected in that filter, as unknown
		assertRejectedInFilter(filter.field(), filter.operator(),
				cause -> assertRejectedAsUnknownFilterField(filter.field(), cause),
				() -> criteria.validate(SearchStocksWhiteList.instance()));
	}

}

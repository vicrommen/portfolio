package com.vromero.portfolio.order_service.order.infrastructure.catalog.rest;

import static com.vromero.portfolio.order_service.utils.assertions.order.catalog.rest.AvailableProductsResponseAssertions.assertConvertedInto;
import static com.vromero.portfolio.order_service.utils.assertions.order.catalog.rest.AvailableProductsResponseAssertions.assertRejectedAsUnexpected;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.application.place.CatalogProducts;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.ProductNameMother;
import com.vromero.portfolio.order_service.utils.mothers.order.catalog.rest.AvailableProductsResponseMother;
import com.vromero.portfolio.order_service.utils.mothers.order.place.CatalogProductMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;

class AvailableProductsResponseTest {

	@Test
	void convertsEveryProductInItsOrder() {
		// Given a page with two products, in different currencies
		CatalogProduct inEuros = CatalogProductMother.random();
		CatalogProduct inYen = CatalogProductMother.inYen();
		AvailableProductsResponse response = AvailableProductsResponseMother.from(inEuros, inYen);

		// When it is converted
		CatalogProducts converted = response.toCatalogProducts();

		// Then every part of every product is kept
		assertConvertedInto(List.of(inEuros, inYen), converted);
	}

	@Test
	void convertsAPageWithoutProducts() {
		// Given a page without products, since none of those asked for is available
		AvailableProductsResponse response = AvailableProductsResponseMother.from();

		// When it is converted
		CatalogProducts converted = response.toCatalogProducts();

		// Then there are no products
		assertConvertedInto(List.of(), converted);
	}

	@ParameterizedTest
	@MethodSource("invalidProducts")
	void rejectsAnInvalidProductAsAnUnexpectedError(AvailableProductsResponse response) {
		// Given a page with a product that breaks a rule of the domain
		// When it is converted
		// Then it is rejected, but not as an invalid value sent by the client
		assertRejectedAsUnexpected(response::toCatalogProducts);
	}

	private static Stream<Arguments> invalidProducts() {
		return Stream.of(
				argumentSet("no id", AvailableProductsResponseMother.withId(null)),
				argumentSet("an id that is not version 4",
						AvailableProductsResponseMother.withId(ProductIdMother.nonVersion4Value())),
				argumentSet("no name", AvailableProductsResponseMother.withName(null)),
				argumentSet("a blank name", AvailableProductsResponseMother.withName(ProductNameMother.blankValue())),
				argumentSet("no price", AvailableProductsResponseMother.withoutPrice()),
				argumentSet("no amount", AvailableProductsResponseMother.withAmount(null)),
				argumentSet("a negative amount",
						AvailableProductsResponseMother.withAmount(MoneyMother.negativeAmount())),
				argumentSet("no currency", AvailableProductsResponseMother.withCurrency(null)));
	}

}

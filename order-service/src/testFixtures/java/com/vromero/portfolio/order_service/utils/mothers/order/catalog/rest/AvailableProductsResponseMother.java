package com.vromero.portfolio.order_service.utils.mothers.order.catalog.rest;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.infrastructure.catalog.rest.AvailableProductsResponse;
import com.vromero.portfolio.order_service.order.infrastructure.catalog.rest.AvailableProductsResponse.Item;
import com.vromero.portfolio.order_service.order.infrastructure.catalog.rest.AvailableProductsResponse.Money;
import com.vromero.portfolio.order_service.utils.mothers.order.place.CatalogProductMother;

/**
 * Creates {@link AvailableProductsResponse} instances for tests: the answers of catalog-service. Each
 * {@code withX} method returns a page with a single valid product with that part changed.
 */
public final class AvailableProductsResponseMother {

	private AvailableProductsResponseMother() {
	}

	/** The page with the given products, in their order. */
	public static AvailableProductsResponse from(CatalogProduct... products) {
		return new AvailableProductsResponse(Stream.of(products).map(AvailableProductsResponseMother::item).toList());
	}

	public static AvailableProductsResponse withId(UUID id) {
		Item valid = validItem();
		return of(new Item(id, valid.name(), valid.price()));
	}

	public static AvailableProductsResponse withName(String name) {
		Item valid = validItem();
		return of(new Item(valid.id(), name, valid.price()));
	}

	public static AvailableProductsResponse withoutPrice() {
		Item valid = validItem();
		return of(new Item(valid.id(), valid.name(), null));
	}

	public static AvailableProductsResponse withAmount(BigDecimal amount) {
		Item valid = validItem();
		return of(new Item(valid.id(), valid.name(), new Money(amount, valid.price().currency())));
	}

	public static AvailableProductsResponse withCurrency(Currency currency) {
		Item valid = validItem();
		return of(new Item(valid.id(), valid.name(), new Money(valid.price().amount(), currency)));
	}

	private static AvailableProductsResponse of(Item item) {
		return new AvailableProductsResponse(List.of(item));
	}

	private static Item validItem() {
		return item(CatalogProductMother.random());
	}

	private static Item item(CatalogProduct product) {
		return new Item(product.id().value(), product.name().value(),
				new Money(product.price().amount(), product.price().currency()));
	}

}

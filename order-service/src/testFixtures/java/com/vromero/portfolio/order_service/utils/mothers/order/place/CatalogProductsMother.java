package com.vromero.portfolio.order_service.utils.mothers.order.place;

import java.util.List;
import java.util.stream.Stream;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.application.place.CatalogProducts;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;

/**
 * Creates {@link CatalogProducts} instances for tests.
 */
public final class CatalogProductsMother {

	private CatalogProductsMother() {
	}

	public static CatalogProducts of(CatalogProduct... products) {
		return new CatalogProducts(List.of(products));
	}

	/** The products of the given lines, with their names and prices. */
	public static CatalogProducts from(OrderLine... lines) {
		return new CatalogProducts(Stream.of(lines).map(CatalogProductMother::from).toList());
	}

}

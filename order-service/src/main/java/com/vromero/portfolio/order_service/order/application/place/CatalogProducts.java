package com.vromero.portfolio.order_service.order.application.place;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.ProductsNotAvailableException;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLines;

/**
 * The products that the {@link ProductCatalog} has available, of those it was asked for: it completes with
 * their names and prices the lines that a customer asks for.
 */
public record CatalogProducts(List<CatalogProduct> value) {

	public CatalogProducts {
		value = List.copyOf(value);
	}

	/**
	 * The lines of the order: the products and quantities requested, in their order, with the names and
	 * prices of these products.
	 *
	 * @throws ProductsNotAvailableException if any product requested is not one of these, naming all of them
	 */
	OrderLines toOrderLines(RequestedLines requested) {
		Map<ProductId, CatalogProduct> byId = value.stream()
				.collect(Collectors.toMap(CatalogProduct::id, Function.identity()));
		requireAll(requested, byId);
		return OrderLines.of(requested.value().stream()
				.map(line -> byId.get(line.productId()).toOrderLine(line.quantity()))
				.toList());
	}

	private static void requireAll(RequestedLines requested, Map<ProductId, CatalogProduct> byId) {
		List<ProductId> missing = requested.productIds().stream().filter(id -> !byId.containsKey(id)).toList();
		if (!missing.isEmpty()) {
			throw new ProductsNotAvailableException(missing);
		}
	}

}

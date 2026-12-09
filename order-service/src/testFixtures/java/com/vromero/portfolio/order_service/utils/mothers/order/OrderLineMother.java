package com.vromero.portfolio.order_service.utils.mothers.order;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.Price;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.ProductName;
import com.vromero.portfolio.order_service.order.domain.line.Quantity;

/**
 * Creates {@link OrderLine} instances for tests, built from the mothers of its parts.
 */
public final class OrderLineMother {

	private OrderLineMother() {
	}

	public static OrderLine random() {
		return of(ProductIdMother.random(), ProductNameMother.random(), PriceMother.random(),
				QuantityMother.random());
	}

	/** The given line with a different quantity. */
	public static OrderLine withQuantity(OrderLine line, Quantity quantity) {
		return of(line.productId(), line.productName(), line.unitPrice(), quantity);
	}

	/** A copy of the given line, built from the same parts. */
	public static OrderLine copyOf(OrderLine line) {
		return of(line.productId(), line.productName(), line.unitPrice(), line.quantity());
	}

	/** A line with the given parts, for scenarios about missing parts. */
	public static OrderLine of(ProductId productId, ProductName productName, Price unitPrice, Quantity quantity) {
		return OrderLine.of(productId, productName, unitPrice, quantity);
	}

	/** A line of the given product, with a fixed product name. */
	public static OrderLine forProduct(ProductId productId, Price unitPrice, Quantity quantity) {
		return of(productId, ProductNameMother.random(), unitPrice, quantity);
	}

	/** The given line with a different unit price. */
	public static OrderLine withUnitPrice(OrderLine line, Price unitPrice) {
		return of(line.productId(), line.productName(), unitPrice, line.quantity());
	}

	/** The given line with a different product name. */
	public static OrderLine withProductName(OrderLine line, ProductName productName) {
		return of(line.productId(), productName, line.unitPrice(), line.quantity());
	}

}

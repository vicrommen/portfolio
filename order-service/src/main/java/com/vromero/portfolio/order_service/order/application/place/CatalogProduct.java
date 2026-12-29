package com.vromero.portfolio.order_service.order.application.place;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.Price;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.ProductName;
import com.vromero.portfolio.order_service.order.domain.line.Quantity;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * A product that can be bought, as the {@link ProductCatalog} knows it now: what an order copies of it.
 * Every part is mandatory.
 */
public record CatalogProduct(ProductId id, ProductName name, Price price) {

	public CatalogProduct {
		requireNonNull(ValueUtils.of("id", id));
		requireNonNull(ValueUtils.of("name", name));
		requireNonNull(ValueUtils.of("price", price));
	}

	/** The line of an order that asks for the given quantity of this product, at its price of now. */
	OrderLine toOrderLine(Quantity quantity) {
		return OrderLine.of(id, name, price, quantity);
	}

}

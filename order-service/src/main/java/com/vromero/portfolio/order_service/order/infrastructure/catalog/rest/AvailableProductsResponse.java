package com.vromero.portfolio.order_service.order.infrastructure.catalog.rest;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.application.place.CatalogProducts;
import com.vromero.portfolio.order_service.order.domain.line.Price;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.ProductName;
import com.vromero.portfolio.shared_kernel.domain.DomainException;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * The page of available products that catalog-service answers, with only the members that this service
 * reads: the others are ignored. It is not shared with catalog-service, so each one changes on its own.
 */
public record AvailableProductsResponse(List<Item> items) {

	/** The products of the page, as the use case receives them. */
	CatalogProducts toCatalogProducts() {
		return new CatalogProducts(items.stream().map(Item::toCatalogProduct).toList());
	}

	public record Item(UUID id, String name, Money price) {

		/**
		 * The product, validated by the domain. A rejection is not let through as such: the API would answer
		 * it as an invalid value of the order, which the client did not send.
		 */
		CatalogProduct toCatalogProduct() {
			try {
				return new CatalogProduct(ProductId.of(id), ProductName.of(name),
						ValueUtils.ofNullable(price, Money::toPrice));
			}
			catch (DomainException exception) {
				throw new IllegalStateException("catalog-service answered an invalid product: " + id, exception);
			}
		}

	}

	public record Money(BigDecimal amount, Currency currency) {

		Price toPrice() {
			return Price.of(amount, currency);
		}

	}

}

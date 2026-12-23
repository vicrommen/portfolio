package com.vromero.portfolio.inventory_service.stock.domain.product;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.ShortText;

/**
 * Name of a product: a copy, since products are not managed by this service, kept to show the stock
 * without asking another service for it. It may be outdated, so no rule is based on it.
 */
@ValueObjectName("productName")
public final class ProductName extends ShortText {

	private ProductName(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static ProductName of(String value) {
		return ValueUtils.ofNullable(value, ProductName::new);
	}

}

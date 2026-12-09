package com.vromero.portfolio.order_service.order.domain.line;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.text.ShortText;

/**
 * ProductName or town of an address.
 */
@ValueObjectName("productName")
public final class ProductName extends ShortText {

	private ProductName(String value) {
		super(value);
	}

	public static ProductName of(String value) {
		return new ProductName(value);
	}

}

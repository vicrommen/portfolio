package com.vromero.portfolio.order_service.order.domain.line;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.ShortText;

/**
 * ProductName or town of an address.
 */
@ValueObjectName("productName")
public final class ProductName extends ShortText {

	private ProductName(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static ProductName of(String value) {
		return ValueUtils.ofNullable(value, ProductName::new);
	}

}

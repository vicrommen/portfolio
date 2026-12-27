package com.vromero.portfolio.catalog_service.product.domain.detail;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.ShortText;

/**
 * Name of a product, as it is shown in the catalog. A single line.
 */
@ValueObjectName("name")
public final class ProductName extends ShortText {

	private ProductName(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static ProductName of(String value) {
		return ValueUtils.ofNullable(value, ProductName::new);
	}

}

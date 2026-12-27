package com.vromero.portfolio.catalog_service.product.domain;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Unique identifier of a product. Validation and equality are defined by {@link Id}.
 */
@ValueObjectName("productId")
public final class ProductId extends Id {

	private ProductId(UUID value) {
		super(value);
	}

	public static ProductId generate() {
		return new ProductId(newValue());
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static ProductId of(UUID value) {
		return ValueUtils.ofNullable(value, ProductId::new);
	}

}

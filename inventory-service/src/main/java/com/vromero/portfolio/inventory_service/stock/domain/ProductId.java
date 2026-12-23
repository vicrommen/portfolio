package com.vromero.portfolio.inventory_service.stock.domain;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Identifier of a product, which also identifies its stock: there is one stock per product. Products
 * are managed by the catalog, not by this service, so the identifier is never generated here: it is
 * only rebuilt from an existing value. Validation and equality are defined by {@link Id}.
 */
@ValueObjectName("productId")
public final class ProductId extends Id {

	private ProductId(UUID value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static ProductId of(UUID value) {
		return ValueUtils.ofNullable(value, ProductId::new);
	}

}

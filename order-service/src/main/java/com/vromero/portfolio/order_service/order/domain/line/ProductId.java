package com.vromero.portfolio.order_service.order.domain.line;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Identifier of a product in an order line. Products are managed by the catalog, not by this
 * service, so the identifier is never generated here: it is only rebuilt from an existing value.
 * Validation and equality are defined by {@link Id}.
 */
@ValueObjectName("productId")
public final class ProductId extends Id {

	private ProductId(UUID value) {
		super(value);
	}

	public static ProductId of(UUID value) {
		return new ProductId(value);
	}

}

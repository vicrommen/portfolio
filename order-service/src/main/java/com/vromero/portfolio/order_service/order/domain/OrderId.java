package com.vromero.portfolio.order_service.order.domain;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Unique identifier of an order. Validation and equality are defined by {@link Id}.
 */
@ValueObjectName("orderId")
public final class OrderId extends Id {

	private OrderId(UUID value) {
		super(value);
	}

	public static OrderId generate() {
		return new OrderId(newValue());
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static OrderId of(UUID value) {
		return ValueUtils.ofNullable(value, OrderId::new);
	}

}

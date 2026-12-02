package com.vromero.portfolio.order_service.order.domain;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.Id;

/**
 * Unique identifier of an order. Validation and equality are defined by {@link Id}.
 */
public final class OrderId extends Id {

	private OrderId(UUID value) {
		super(value);
	}

	private OrderId(String value) {
		super(value);
	}

	public static OrderId generate() {
		return new OrderId(newValue());
	}

	public static OrderId of(UUID value) {
		return new OrderId(value);
	}

	public static OrderId of(String value) {
		return new OrderId(value);
	}

}

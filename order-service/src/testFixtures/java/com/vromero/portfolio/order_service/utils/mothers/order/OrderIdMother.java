package com.vromero.portfolio.order_service.utils.mothers.order;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.domain.OrderId;

/**
 * Creates {@link OrderId} instances and order id inputs for tests.
 */
public final class OrderIdMother {

	private OrderIdMother() {
	}

	public static OrderId random() {
		return OrderId.generate();
	}

	public static OrderId withValue(UUID value) {
		return OrderId.of(value);
	}

	public static UUID validValue() {
		return UUID.randomUUID();
	}

	public static String validValueAsString() {
		return validValue().toString();
	}

	public static String malformedValue() {
		return "not-a-uuid";
	}

	public static UUID nonVersion4Value() {
		return UUID.nameUUIDFromBytes("order".getBytes(StandardCharsets.UTF_8));
	}

}

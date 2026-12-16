package com.vromero.portfolio.order_service.utils.mothers.order;

import java.util.UUID;

import com.vromero.portfolio.order_service.order.domain.OrderId;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Creates {@link OrderId} instances and order id inputs for tests. Raw values come from the shared
 * {@link IdMother}, so every identifier in the platform is tested with the same inputs.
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

	/** An id that holds the given number, so that the ids of several numbers sort as their numbers. */
	public static OrderId numbered(int number) {
		return withValue(IdMother.numberedValue(number));
	}

	public static UUID validValue() {
		return IdMother.validValue();
	}

	public static UUID nonVersion4Value() {
		return IdMother.nonVersion4Value();
	}

}

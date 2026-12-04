package com.vromero.portfolio.order_service.utils.mothers.order;

import java.util.UUID;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Creates {@link CustomerId} instances and customer id inputs for tests. Raw values come from the shared
 * {@link IdMother}, so every identifier in the platform is tested with the same inputs.
 */
public final class CustomerIdMother {

	private CustomerIdMother() {
	}

	public static CustomerId random() {
		return CustomerId.of(IdMother.validValue());
	}

	public static CustomerId withValue(UUID value) {
		return CustomerId.of(value);
	}

	public static UUID validValue() {
		return IdMother.validValue();
	}

	public static UUID nonVersion4Value() {
		return IdMother.nonVersion4Value();
	}

}

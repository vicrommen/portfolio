package com.vromero.portfolio.order_service.order.domain;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Identifier of the customer who placed an order. Its value is the id of the user in the identity
 * provider, which manages customers outside this service, so the identifier is never generated here:
 * it is only rebuilt from an existing value. Validation and equality are defined by {@link Id}.
 */
@ValueObjectName("customerId")
public final class CustomerId extends Id {

	private CustomerId(UUID value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0016). */
	public static CustomerId of(UUID value) {
		return ValueUtils.ofNullable(value, CustomerId::new);
	}

}

package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.productupdated.v1;

import java.util.Optional;
import java.util.UUID;

/**
 * What this service reads from the payload of a {@code product.updated.v1} event of catalog-service: the
 * product and its new name, which is {@code null} if it did not change.
 */
record ProductUpdatedPayload(UUID productId, String name) {

	/** The new name of the product, or empty if it did not change. */
	Optional<String> newName() {
		return Optional.ofNullable(name);
	}

}

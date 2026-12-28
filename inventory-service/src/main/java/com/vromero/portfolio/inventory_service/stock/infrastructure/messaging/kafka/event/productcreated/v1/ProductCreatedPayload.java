package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.productcreated.v1;

import java.util.UUID;

/**
 * What this service reads from the payload of a {@code product.created.v1} event of catalog-service: the
 * product and its name.
 */
record ProductCreatedPayload(UUID productId, String name) {
}

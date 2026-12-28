package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event;

import java.util.UUID;

/**
 * An event received from another service: its id, the same one each time it is delivered, and its payload.
 */
public record Event<E>(UUID id, E payload) {
}

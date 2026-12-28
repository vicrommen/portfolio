package com.vromero.portfolio.inventory_service.utils.mothers.stock.messaging.kafka;

import java.util.UUID;

import org.apache.kafka.clients.producer.ProducerRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the messages of the {@code product.updated.v1} events, as Debezium publishes them from the outbox of
 * catalog-service (ADR-0092): the parts that did not change are {@code null}. The members are literals: they
 * are the contract between both services.
 */
public final class ProductUpdatedMessageMother {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ProductUpdatedMessageMother() {
	}

	/** A product whose name was updated, in a new event. */
	public static ProducerRecord<String, String> withName(UUID productId, String newName) {
		return withName(UUID.randomUUID(), productId, newName);
	}

	/** A product whose name was updated, in the event with the given id. */
	public static ProducerRecord<String, String> withName(UUID eventId, UUID productId, String newName) {
		return message(eventId, productId,
				payload(JSON.writeValueAsString(productId), JSON.writeValueAsString(newName), "null"));
	}

	/** A product whose description was updated, and not its name. */
	public static ProducerRecord<String, String> withoutName(UUID productId) {
		return message(UUID.randomUUID(), productId,
				payload(JSON.writeValueAsString(productId), "null", "\"Light and comfortable\""));
	}

	public static ProducerRecord<String, String> withoutProductId() {
		return message(UUID.randomUUID(), UUID.randomUUID(), payload("null", "\"Backpack\"", "null"));
	}

	/** A message whose payload is not JSON. */
	public static ProducerRecord<String, String> withUnreadablePayload(UUID eventId) {
		return message(eventId, UUID.randomUUID(), "{broken");
	}

	private static String payload(String productId, String name, String description) {
		return """
				{
				  "productId": %s,
				  "name": %s,
				  "description": %s,
				  "price": null,
				  "occurredAt": "%s"
				}
				""".formatted(productId, name, description, ProductEventMessageMother.OCCURRED_AT);
	}

	private static ProducerRecord<String, String> message(UUID eventId, UUID key, String payload) {
		return ProductEventMessageMother.of(eventId.toString(), "product.updated.v1", key, payload);
	}

}

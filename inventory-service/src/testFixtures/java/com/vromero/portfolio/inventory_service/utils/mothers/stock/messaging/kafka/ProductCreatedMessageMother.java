package com.vromero.portfolio.inventory_service.utils.mothers.stock.messaging.kafka;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.kafka.clients.producer.ProducerRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the messages of the {@code product.created.v1} events, as Debezium publishes them from the outbox of
 * catalog-service (ADR-0092). The topic, the headers and the members are literals: they are the contract
 * between both services.
 * <p>
 * All of them go to the same partition, so they are processed in the order in which they are sent.
 */
public final class ProductCreatedMessageMother {

	private static final String TOPIC = "catalog-service.product.events";
	private static final int PARTITION = 0;
	private static final String OCCURRED_AT = "2026-12-28T10:00:00.123456Z";
	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ProductCreatedMessageMother() {
	}

	/** A product created with a valid name. */
	public static ProducerRecord<String, String> random() {
		return of(UUID.randomUUID(), "Running shoes");
	}

	/** A product created with the given name, in a new event. */
	public static ProducerRecord<String, String> of(UUID productId, String name) {
		return of(UUID.randomUUID(), productId, name);
	}

	/** A product created with the given name, in the event with the given id. */
	public static ProducerRecord<String, String> of(UUID eventId, UUID productId, String name) {
		return message(eventId.toString(), productId, payload(JSON.writeValueAsString(productId), name));
	}

	public static ProducerRecord<String, String> withoutProductId() {
		return message(UUID.randomUUID().toString(), UUID.randomUUID(), payload("null", "Running shoes"));
	}

	/** A message whose payload is not JSON. */
	public static ProducerRecord<String, String> withUnreadablePayload(UUID eventId) {
		return message(eventId.toString(), UUID.randomUUID(), "{broken");
	}

	public static ProducerRecord<String, String> withEventId(String eventId) {
		UUID productId = UUID.randomUUID();
		return message(eventId, productId, payload(JSON.writeValueAsString(productId), "Running shoes"));
	}

	public static ProducerRecord<String, String> withoutHeader(String name) {
		ProducerRecord<String, String> message = random();
		message.headers().remove(name);
		return message;
	}

	private static String payload(String productId, String name) {
		return """
				{
				  "productId": %s,
				  "name": %s,
				  "description": "Light and comfortable",
				  "price": {"amount": "59.99", "currency": "EUR"},
				  "occurredAt": "%s"
				}
				""".formatted(productId, JSON.writeValueAsString(name), OCCURRED_AT);
	}

	private static ProducerRecord<String, String> message(String eventId, UUID key, String payload) {
		ProducerRecord<String, String> message = new ProducerRecord<>(TOPIC, PARTITION, key.toString(), payload);
		message.headers()
				.add("id", bytes(eventId))
				.add("eventType", bytes("product.created.v1"))
				.add("occurredAt", bytes(OCCURRED_AT))
				.add("traceparent", bytes("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"))
				// Without vendor data, the usual case, the header is sent with a null value.
				.add("tracestate", null);
		return message;
	}

	private static byte[] bytes(String text) {
		return text.getBytes(StandardCharsets.UTF_8);
	}

}

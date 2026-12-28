package com.vromero.portfolio.inventory_service.utils.mothers.stock.messaging.kafka;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.kafka.clients.producer.ProducerRecord;

/**
 * Creates the messages of the events of the products, whatever their type, as Debezium publishes them from the
 * outbox of catalog-service (ADR-0092). The topic and the headers are literals: they are the contract between
 * both services.
 * <p>
 * All of them go to the same partition, so they are processed in the order in which they are sent.
 */
final class ProductEventMessageMother {

	static final String OCCURRED_AT = "2026-12-28T10:00:00.123456Z";

	private static final String TOPIC = "catalog-service.product.events";
	private static final int PARTITION = 0;

	private ProductEventMessageMother() {
	}

	static ProducerRecord<String, String> of(String eventId, String eventType, UUID key, String payload) {
		ProducerRecord<String, String> message = new ProducerRecord<>(TOPIC, PARTITION, key.toString(), payload);
		message.headers()
				.add("id", bytes(eventId))
				.add("eventType", bytes(eventType))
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

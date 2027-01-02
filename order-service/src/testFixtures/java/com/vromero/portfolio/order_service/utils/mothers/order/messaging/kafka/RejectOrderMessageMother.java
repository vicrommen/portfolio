package com.vromero.portfolio.order_service.utils.mothers.order.messaging.kafka;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.kafka.clients.producer.ProducerRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the messages of the {@code reject-order.v1} commands, as orchestration-service sends them. The topic, the headers
 * and the members are literals: they are the contract between both services.
 * <p>
 * All of them go to the same partition, so they are processed in the order in which they are sent.
 */
public final class RejectOrderMessageMother {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final String TOPIC = "order-service.commands";
	private static final int PARTITION = 0;

	private RejectOrderMessageMother() {
	}

	/** A command that rejects the order with the given id for the given reason, any of which may be missing. */
	public static ProducerRecord<String, String> of(UUID commandId, UUID orderId, String rejectionReason) {
		return message(commandId, """
				{"orderId": %s, "rejectionReason": %s}""".formatted(JSON.writeValueAsString(orderId),
						JSON.writeValueAsString(rejectionReason)));
	}

	/** A message whose payload is not JSON. */
	public static ProducerRecord<String, String> withUnreadablePayload(UUID commandId) {
		return message(commandId, "{broken");
	}

	/** The key is the id of the process that the issuer runs: this service only returns it. */
	private static ProducerRecord<String, String> message(UUID commandId, String payload) {
		ProducerRecord<String, String> message = new ProducerRecord<>(TOPIC, PARTITION, UUID.randomUUID().toString(),
				payload);
		message.headers()
				.add("id", bytes(commandId.toString()))
				.add("commandType", bytes("reject-order.v1"))
				.add("replyTo", bytes("orchestration-service.replies"))
				.add("traceparent", bytes("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"));
		return message;
	}

	private static byte[] bytes(String text) {
		return text.getBytes(StandardCharsets.UTF_8);
	}

}

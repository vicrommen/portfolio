package com.vromero.portfolio.inventory_service.utils.mothers.adjustment.messaging.kafka;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.kafka.clients.producer.ProducerRecord;

import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the messages of the {@code confirm-stock-reservation.v1} commands, as orchestration-service sends them. The topic,
 * the headers and the members are literals: they are the contract between both services.
 * <p>
 * All of them go to the same partition, so they are processed in the order in which they are sent.
 */
public final class ConfirmStockReservationMessageMother {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final String TOPIC = "inventory-service.commands";
	private static final int PARTITION = 0;

	private ConfirmStockReservationMessageMother() {
	}

	/**
	 * A command that confirms the adjustment with the given id, which may be missing. Its key is the id of the
	 * process that the issuer runs, such as an order: this service only returns it.
	 */
	public static ProducerRecord<String, String> of(UUID commandId, UUID adjustmentId) {
		ProducerRecord<String, String> message = new ProducerRecord<>(TOPIC, PARTITION, UUID.randomUUID().toString(),
				"""
				{"adjustmentId": %s}""".formatted(JSON.writeValueAsString(adjustmentId)));
		message.headers()
				.add("id", bytes(commandId.toString()))
				.add("commandType", bytes("confirm-stock-reservation.v1"))
				.add("replyTo", bytes("orchestration-service.replies"))
				.add("traceparent", bytes("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"));
		return message;
	}

	private static byte[] bytes(String text) {
		return text.getBytes(StandardCharsets.UTF_8);
	}

}

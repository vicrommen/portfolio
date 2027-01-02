package com.vromero.portfolio.inventory_service.utils.mothers.adjustment.messaging.kafka;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.kafka.clients.producer.ProducerRecord;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;

import tools.jackson.databind.json.JsonMapper;

/**
 * Creates the messages of the {@code reserve-stock.v1} commands, as orchestration-service sends them. The topic, the headers
 * and the members are literals: they are the contract between both services.
 * <p>
 * All of them go to the same partition, so they are processed in the order in which they are sent.
 */
public final class ReserveStockMessageMother {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private static final String TOPIC = "inventory-service.commands";
	private static final int PARTITION = 0;

	private ReserveStockMessageMother() {
	}

	/** A command that reserves a unit of a product without stock. */
	public static ProducerRecord<String, String> random() {
		return withProduct(UUID.randomUUID(), 1);
	}

	/** A command that reserves the given units of each product, in the adjustment with the given id. */
	public static ProducerRecord<String, String> of(UUID commandId, UUID adjustmentId, Map<ProductId, Integer> units) {
		return message(commandId.toString(), payload(adjustmentId, units.entrySet().stream()
				.map(product -> product(product.getKey().value(), product.getValue()))
				.collect(Collectors.joining(", ", "[", "]"))));
	}

	/** A command whose adjustment has the given id, which may be missing. */
	public static ProducerRecord<String, String> withAdjustmentId(UUID adjustmentId) {
		return withPayload(payload(adjustmentId, "[" + product(UUID.randomUUID(), 1) + "]"));
	}

	/** A command that reserves a single product, whose id and units may be missing. */
	public static ProducerRecord<String, String> withProduct(UUID productId, Integer units) {
		return withPayload(payload(UUID.randomUUID(), "[" + product(productId, units) + "]"));
	}

	/** A command that reserves the same product twice. */
	public static ProducerRecord<String, String> withRepeatedProduct(UUID productId) {
		return withPayload(payload(UUID.randomUUID(), "[" + product(productId, 1) + ", " + product(productId, 2) + "]"));
	}

	public static ProducerRecord<String, String> withoutProducts() {
		return withPayload(payload(UUID.randomUUID(), "null"));
	}

	public static ProducerRecord<String, String> withAnEmptyListOfProducts() {
		return withPayload(payload(UUID.randomUUID(), "[]"));
	}

	/** A message whose payload is not JSON. */
	public static ProducerRecord<String, String> withUnreadablePayload(UUID commandId) {
		return message(commandId.toString(), "{broken");
	}

	public static ProducerRecord<String, String> withCommandId(String commandId) {
		return message(commandId, random().value());
	}

	/** A valid message of a command of the given type. */
	public static ProducerRecord<String, String> withCommandType(String commandType) {
		return withHeader("commandType", commandType);
	}

	/** A command whose issuer reads its replies in the given topic. */
	public static ProducerRecord<String, String> withReplyTo(String replyTo) {
		return withHeader("replyTo", replyTo);
	}

	private static ProducerRecord<String, String> withHeader(String name, String value) {
		ProducerRecord<String, String> message = withoutHeader(name);
		message.headers().add(name, bytes(value));
		return message;
	}

	public static ProducerRecord<String, String> withoutHeader(String name) {
		ProducerRecord<String, String> message = random();
		message.headers().remove(name);
		return message;
	}

	public static ProducerRecord<String, String> withoutKey(UUID commandId) {
		ProducerRecord<String, String> message = message(commandId.toString(), random().value());
		return new ProducerRecord<>(TOPIC, PARTITION, (String) null, message.value(), message.headers());
	}

	private static String payload(UUID adjustmentId, String products) {
		return """
				{
				  "adjustmentId": %s,
				  "products": %s
				}
				""".formatted(JSON.writeValueAsString(adjustmentId), products);
	}

	private static String product(UUID productId, Integer units) {
		return """
				{"productId": %s, "units": %s}""".formatted(JSON.writeValueAsString(productId), units);
	}

	private static ProducerRecord<String, String> withPayload(String payload) {
		return message(UUID.randomUUID().toString(), payload);
	}

	/** The key is the id of the process that the issuer runs, such as an order: this service only returns it. */
	private static ProducerRecord<String, String> message(String commandId, String payload) {
		ProducerRecord<String, String> message = new ProducerRecord<>(TOPIC, PARTITION, UUID.randomUUID().toString(),
				payload);
		message.headers()
				.add("id", bytes(commandId))
				.add("commandType", bytes("reserve-stock.v1"))
				.add("replyTo", bytes("orchestration-service.replies"))
				.add("traceparent", bytes("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"));
		return message;
	}

	private static byte[] bytes(String text) {
		return text.getBytes(StandardCharsets.UTF_8);
	}

}

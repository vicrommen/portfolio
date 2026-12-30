package com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Reusable assertions for the events of the stock stored in the outbox ({@link OutboxEventEntity}).
 * Types, members and values are literals: they are the contract that consumers rely on (ADR-0051).
 */
public final class StockOutboxEventAssertions {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private StockOutboxEventAssertions() {
	}

	/**
	 * The event records that the stock was registered: a {@code stock.registered.v1} event of the stock,
	 * that happened when it was created, and whose payload carries its product, the name of the product
	 * and its units.
	 */
	public static void assertRegistered(Stock expected, OutboxEventEntity actual) {
		assertOfTheStock(expected, "stock.registered.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.createdAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "productName": %s,
				  "quantity": %d,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), JSON.writeValueAsString(expected.productName().value()),
				expected.quantity().value(), expected.createdAt().value()), actual);
	}

	/**
	 * The event records that the stock was renamed: a {@code stock.renamed.v1} event of the stock, that
	 * happened when it was last updated, and whose payload carries its product and the new name.
	 */
	public static void assertRenamed(Stock expected, OutboxEventEntity actual) {
		assertOfTheStock(expected, "stock.renamed.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "productName": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), JSON.writeValueAsString(expected.productName().value()),
				expected.updatedAt().value()), actual);
	}

	/**
	 * The event records that the stock was adjusted by the movement: a {@code stock.adjusted.v1} event of
	 * the stock, that happened when it was last updated, and whose payload carries its product, the
	 * movement with its change, and the units after it.
	 */
	public static void assertAdjusted(Stock expected, StockMovement movement, OutboxEventEntity actual) {
		assertOfTheStock(expected, "stock.adjusted.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "movementId": "%s",
				  "change": %d,
				  "quantity": %d,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), movement.id().value(), movement.change().value(),
				expected.quantity().value(), expected.updatedAt().value()), actual);
	}

	/**
	 * The event records that the units of the movement were reserved: a {@code stock.reserved.v1} event of the
	 * stock, that happened when it was last updated, and whose payload carries its product, the movement with
	 * its change, and the units reserved after it.
	 */
	public static void assertReserved(Stock expected, StockMovement movement, OutboxEventEntity actual) {
		assertOfTheStock(expected, "stock.reserved.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "movementId": "%s",
				  "change": %d,
				  "reserved": %d,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), movement.id().value(), movement.change().value(),
				expected.reserved().value(), expected.updatedAt().value()), actual);
	}

	/**
	 * The event records that the movement, whose units were reserved, was confirmed: a
	 * {@code stock.reservation-confirmed.v1} event of the stock, that happened when it was last updated, and whose
	 * payload carries its product, the movement with its change, and the units in stock and reserved after it.
	 */
	public static void assertReservationConfirmed(Stock expected, StockMovement movement, OutboxEventEntity actual) {
		assertOfTheStock(expected, "stock.reservation-confirmed.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "movementId": "%s",
				  "change": %d,
				  "quantity": %d,
				  "reserved": %d,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), movement.id().value(), movement.change().value(),
				expected.quantity().value(), expected.reserved().value(), expected.updatedAt().value()), actual);
	}

	/**
	 * The event records that the movement, whose units were reserved, was cancelled: a
	 * {@code stock.reservation-cancelled.v1} event of the stock, that happened when it was last updated, and whose
	 * payload carries its product, the movement with its change, and the units reserved after it.
	 */
	public static void assertReservationCancelled(Stock expected, StockMovement movement, OutboxEventEntity actual) {
		assertOfTheStock(expected, "stock.reservation-cancelled.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "movementId": "%s",
				  "change": %d,
				  "reserved": %d,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), movement.id().value(), movement.change().value(),
				expected.reserved().value(), expected.updatedAt().value()), actual);
	}

	/** The adjustment by the movement added one event to those of the stock, and it records it. */
	public static void assertPublishedAsAdjusted(Stock expected, StockMovement movement,
			List<OutboxEventEntity> before, List<OutboxEventEntity> after) {
		assertAdjusted(expected, movement, onlyAdded(before, after));
	}

	/** The registration published one event, the first of the stock, and it records it. */
	public static void assertPublishedAsRegistered(Stock expected, List<OutboxEventEntity> actual) {
		assertRegistered(expected, onlyAdded(List.of(), actual));
	}

	/** The change of name added one event to those of the stock, and it records it. */
	public static void assertPublishedAsRenamed(Stock expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> after) {
		assertRenamed(expected, onlyAdded(before, after));
	}

	/** The event added to those of the stock, which has to be only one. */
	private static OutboxEventEntity onlyAdded(List<OutboxEventEntity> before, List<OutboxEventEntity> after) {
		List<UUID> previous = before.stream().map(OutboxEventEntity::getId).toList();
		List<OutboxEventEntity> added = after.stream().filter(event -> !previous.contains(event.getId())).toList();
		assertThat(after).hasSize(before.size() + 1);
		assertThat(added).hasSize(1);
		return added.getFirst();
	}

	/** An event of the given type of the stock, with a version 4 id. */
	private static void assertOfTheStock(Stock expected, String expectedType, OutboxEventEntity actual) {
		assertThat(actual.getId().version()).isEqualTo(4);
		assertThat(actual.getAggregateType()).isEqualTo("stock");
		assertThat(actual.getAggregateId()).isEqualTo(expected.id().value());
		assertThat(actual.getType()).isEqualTo(expectedType);
	}

	/** The payload is the expected JSON: the same members with the same values, in any order. */
	private static void assertPayload(String expectedJson, OutboxEventEntity actual) {
		assertThat(JSON.readTree(actual.getPayload())).isEqualTo(JSON.readTree(expectedJson));
	}

}

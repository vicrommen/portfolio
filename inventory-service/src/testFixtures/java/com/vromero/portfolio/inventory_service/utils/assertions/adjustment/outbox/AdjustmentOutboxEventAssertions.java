package com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reusable checks for the rows of the outbox with the events of an {@link Adjustment}. Types, members and
 * values are written as literals, never with the constants of the service (ADR-0084).
 */
public final class AdjustmentOutboxEventAssertions {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private AdjustmentOutboxEventAssertions() {
	}

	/** The event records that the units changed at once: an {@code adjustment.applied.v1} event of the adjustment. */
	public static void assertApplied(Adjustment expected, ProductId productId, int change, OutboxEventEntity actual) {
		assertOfTheAdjustment(expected, "adjustment.applied.v1", Map.of(productId, change), actual);
	}

	/** The adjustment published only one event, which records that the units of its products changed at once. */
	public static void assertPublishedAsApplied(Adjustment expected, Map<ProductId, Integer> changes,
			List<OutboxEventEntity> actual) {
		assertThat(actual).hasSize(1);
		assertOfTheAdjustment(expected, "adjustment.applied.v1", changes, actual.getFirst());
	}

	/** The event records that the units were reserved: an {@code adjustment.reserved.v1} event of the adjustment. */
	public static void assertReserved(Adjustment expected, ProductId productId, int change, OutboxEventEntity actual) {
		assertOfTheAdjustment(expected, "adjustment.reserved.v1", Map.of(productId, change), actual);
	}

	/** The adjustment published only one event, which records that the units of its products were reserved. */
	public static void assertPublishedAsReserved(Adjustment expected, Map<ProductId, Integer> changes,
			List<OutboxEventEntity> actual) {
		assertThat(actual).hasSize(1);
		assertOfTheAdjustment(expected, "adjustment.reserved.v1", changes, actual.getFirst());
	}

	/** The event records that the reserved units left: an {@code adjustment.confirmed.v1} event of the adjustment. */
	public static void assertConfirmed(Adjustment expected, ProductId productId, int change, OutboxEventEntity actual) {
		assertOfTheAdjustment(expected, "adjustment.confirmed.v1", Map.of(productId, change), actual);
	}

	/** The adjustment published only one event, which records that the reserved units of its products left. */
	public static void assertPublishedAsConfirmed(Adjustment expected, Map<ProductId, Integer> changes,
			List<OutboxEventEntity> actual) {
		assertThat(actual).hasSize(1);
		assertOfTheAdjustment(expected, "adjustment.confirmed.v1", changes, actual.getFirst());
	}

	/** The event records that the reserved units are available again: an {@code adjustment.cancelled.v1} event of the adjustment. */
	public static void assertCancelled(Adjustment expected, ProductId productId, int change, OutboxEventEntity actual) {
		assertOfTheAdjustment(expected, "adjustment.cancelled.v1", Map.of(productId, change), actual);
	}

	/** The adjustment published only one event, which records that the reserved units are available again. */
	public static void assertPublishedAsCancelled(Adjustment expected, Map<ProductId, Integer> changes,
			List<OutboxEventEntity> actual) {
		assertThat(actual).hasSize(1);
		assertOfTheAdjustment(expected, "adjustment.cancelled.v1", changes, actual.getFirst());
	}

	/**
	 * An event of the given type of the adjustment, that happened when it was last updated, and whose payload
	 * carries the adjustment and the expected change of each product, in any order.
	 */
	private static void assertOfTheAdjustment(Adjustment expected, String expectedType,
			Map<ProductId, Integer> changes, OutboxEventEntity actual) {
		assertThat(actual.getId().version()).isEqualTo(4);
		assertThat(actual.getAggregateType()).isEqualTo("adjustment");
		assertThat(actual.getAggregateId()).isEqualTo(expected.id().value());
		assertThat(actual.getType()).isEqualTo(expectedType);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		JsonNode payload = JSON.readTree(actual.getPayload());
		assertThat(payload.propertyNames()).containsExactlyInAnyOrder("adjustmentId", "changes", "occurredAt");
		assertThat(payload.get("adjustmentId").asString()).isEqualTo(expected.id().value().toString());
		assertThat(payload.get("occurredAt").asString()).isEqualTo(expected.updatedAt().value().toString());
		assertThat(payload.get("changes")).containsExactlyInAnyOrderElementsOf(changes.entrySet().stream()
				.map(change -> JSON.readTree("""
						{ "productId": "%s", "change": %d }
						""".formatted(change.getKey().value(), change.getValue())))
				.toList());
	}

}

package com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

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
		assertOfTheAdjustment(expected, "adjustment.applied.v1", productId, change, actual);
	}

	/** The event records that the units were reserved: an {@code adjustment.reserved.v1} event of the adjustment. */
	public static void assertReserved(Adjustment expected, ProductId productId, int change, OutboxEventEntity actual) {
		assertOfTheAdjustment(expected, "adjustment.reserved.v1", productId, change, actual);
	}

	/** The event records that the reserved units left: an {@code adjustment.confirmed.v1} event of the adjustment. */
	public static void assertConfirmed(Adjustment expected, ProductId productId, int change, OutboxEventEntity actual) {
		assertOfTheAdjustment(expected, "adjustment.confirmed.v1", productId, change, actual);
	}

	/** The event records that the reserved units are available again: an {@code adjustment.cancelled.v1} event of the adjustment. */
	public static void assertCancelled(Adjustment expected, ProductId productId, int change, OutboxEventEntity actual) {
		assertOfTheAdjustment(expected, "adjustment.cancelled.v1", productId, change, actual);
	}

	/**
	 * An event of the given type of the adjustment, that happened when it was last updated, and whose payload
	 * carries the adjustment and the expected change of its only product.
	 */
	private static void assertOfTheAdjustment(Adjustment expected, String expectedType, ProductId productId,
			int change, OutboxEventEntity actual) {
		assertThat(actual.getId().version()).isEqualTo(4);
		assertThat(actual.getAggregateType()).isEqualTo("adjustment");
		assertThat(actual.getAggregateId()).isEqualTo(expected.id().value());
		assertThat(actual.getType()).isEqualTo(expectedType);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertThat(JSON.readTree(actual.getPayload())).isEqualTo(JSON.readTree("""
				{
				  "adjustmentId": "%s",
				  "changes": [ { "productId": "%s", "change": %d } ],
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), productId.value(), change, expected.updatedAt().value())));
	}

}

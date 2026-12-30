package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link StockMovement}.
 */
public final class StockMovementAssertions {

	private StockMovementAssertions() {
	}

	/** The movement has the given parts and was created at the given moment, already confirmed. */
	public static void assertCreatedAsConfirmed(StockMovementId id, ProductId productId, QuantityChange change, Instant now,
			StockMovement actual) {
		assertThat(actual.id()).isEqualTo(id);
		assertThat(actual.productId()).isEqualTo(productId);
		assertThat(actual.change()).isEqualTo(change);
		assertThat(actual.status()).isEqualTo(StockMovementStatus.CONFIRMED);
		assertThat(actual.createdAt().value()).isEqualTo(now);
	}

	/**
	 * Both movements have every part equal. Movements are equal by product and id, so
	 * {@link #assertSameMovement} does not compare their data; this does, for example, to check that a movement is rebuilt from
	 * persistence as it was stored.
	 */
	public static void assertSameState(StockMovement expected, StockMovement actual) {
		assertThat(actual.id()).isEqualTo(expected.id());
		assertThat(actual.productId()).isEqualTo(expected.productId());
		assertThat(actual.change()).isEqualTo(expected.change());
		assertThat(actual.status()).isEqualTo(expected.status());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt());
	}

	/** Both are the same movement, whatever their data: movements are equal by identity. */
	public static void assertSameMovement(StockMovement expected, StockMovement actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertAnotherMovement(StockMovement unexpected, StockMovement actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsMissing(String field, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(field, creation);
	}

}

package com.vromero.portfolio.inventory_service.utils.assertions.adjustment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentStatus;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentStatusNotAllowedException;
import com.vromero.portfolio.inventory_service.adjustment.domain.ConflictingAdjustmentException;
import com.vromero.portfolio.inventory_service.adjustment.domain.InsufficientStockException;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.utils.assertions.stock.UpdatedAtAssertions;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Adjustment}.
 */
public final class AdjustmentAssertions {

	private AdjustmentAssertions() {
	}

	/** It is new, created and updated at the expected moment, and without a version. */
	public static void assertCreatedFrom(AdjustmentId id, AdjustmentStatus status,
			StockChanges changes, Instant now, Adjustment actual) {
		assertThat(actual.id()).isEqualTo(id);
		assertThat(actual.status()).isEqualTo(status);
		assertThat(actual.changes()).isEqualTo(changes);
		assertThat(actual.createdAt().value()).isEqualTo(now);
		assertThat(actual.updatedAt().value()).isEqualTo(now);
		assertThat(actual.version()).isNull();
	}

	/** It is stored for the first time, confirmed, with the expected changes, created and updated at that moment. */
	public static void assertStoredAsApplied(StockChanges changes, Instant moment, Adjustment actual) {
		assertStoredAsNew(AdjustmentStatus.CONFIRMED, changes, moment, actual);
	}

	/** It is stored for the first time, pending, with the expected changes, created and updated at that moment. */
	public static void assertStoredAsReserved(StockChanges changes, Instant moment, Adjustment actual) {
		assertStoredAsNew(AdjustmentStatus.PENDING, changes, moment, actual);
	}

	private static void assertStoredAsNew(AdjustmentStatus status, StockChanges changes, Instant moment,
			Adjustment actual) {
		assertThat(actual.status()).isEqualTo(status);
		assertThat(actual.changes()).isEqualTo(changes);
		assertThat(actual.createdAt().value()).isEqualTo(moment);
		assertThat(actual.updatedAt().value()).isEqualTo(moment);
		assertThat(actual.version().value()).isZero();
	}

	/**
	 * It is the original adjustment, stored as confirmed: updated later and in its next version, and with every
	 * other part as it was.
	 */
	public static void assertStoredAsConfirmed(Adjustment original, Adjustment actual) {
		assertStoredAsChangedTo(AdjustmentStatus.CONFIRMED, original, actual);
	}

	/**
	 * It is the original adjustment, stored as cancelled: updated later and in its next version, and with every
	 * other part as it was.
	 */
	public static void assertStoredAsCancelled(Adjustment original, Adjustment actual) {
		assertStoredAsChangedTo(AdjustmentStatus.CANCELLED, original, actual);
	}

	private static void assertStoredAsChangedTo(AdjustmentStatus status, Adjustment original, Adjustment actual) {
		assertThat(actual.status()).isEqualTo(status);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.changes()).isEqualTo(original.changes());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	public static void assertRejectedAsConflicting(AdjustmentId id, ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOf(ConflictingAdjustmentException.class)
				.hasMessage("adjustment " + id + " was already applied with other products or units");
	}

	/** It is the original adjustment in the expected status, updated at the expected moment. */
	public static void assertChangedTo(AdjustmentStatus status, Instant now, Adjustment original,
			Adjustment actual) {
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.status()).isEqualTo(status);
		assertThat(actual.changes()).isEqualTo(original.changes());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
		assertThat(actual.updatedAt().value()).isEqualTo(now);
		assertThat(actual.version()).isEqualTo(original.version());
	}

	/** Every part is the same, except the version, which is the expected one. */
	public static void assertStoredAs(Adjustment expected, long expectedVersion, Adjustment actual) {
		assertThat(actual.id()).isEqualTo(expected.id());
		assertThat(actual.status()).isEqualTo(expected.status());
		assertThat(actual.changes()).isEqualTo(expected.changes());
		assertThat(actual.stocks()).usingRecursiveFieldByFieldElementComparator()
				.containsExactlyInAnyOrderElementsOf(expected.stocks());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt());
		assertThat(actual.version().value()).isEqualTo(expectedVersion);
	}

	public static void assertRejectedAsUpdatedBeforeCreated(UpdatedAt updatedAt, CreatedAt createdAt,
			ThrowingCallable creation) {
		UpdatedAtAssertions.assertRejectedAsBeforeCreation(updatedAt, createdAt, creation);
	}

	/** The result is a change with an event of the expected type, which carries the changes of the adjustment. */
	public static void assertEmits(Class<? extends AdjustmentEvent> expectedType,
			Result<Adjustment, AdjustmentEvent> actual) {
		Adjustment adjustment = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(expectedType);
		AdjustmentEvent event = actual.event().orElseThrow();
		assertThat(event.adjustmentId()).isEqualTo(adjustment.id());
		assertThat(event.changes()).isEqualTo(adjustment.changes());
		assertThat(event.occurredAt()).isEqualTo(adjustment.updatedAt().value());
	}

	/** The result is the same instance, without an event. */
	public static void assertUnchanged(Adjustment expected, Result<Adjustment, AdjustmentEvent> actual) {
		assertThat(actual.changed()).isFalse();
		assertThat(actual.value()).isSameAs(expected);
		assertThat(actual.event()).isEmpty();
	}

	/** The stock of the product, among those of the adjustment, has the expected units. */
	public static void assertStockUnits(ProductId productId, int expectedQuantity, int expectedReserved,
			Adjustment actual) {
		assertThat(actual.stocks()).filteredOn(stock -> stock.productId().equals(productId))
				.singleElement()
				.satisfies(stock -> {
					assertThat(stock.quantity().value()).isEqualTo(expectedQuantity);
					assertThat(stock.reserved().value()).isEqualTo(expectedReserved);
				});
	}

	public static void assertRejectedAsWithoutStock(ProductId productId, ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOf(StockNotFoundException.class)
				.hasMessage("stock does not exist for products: " + productId);
	}

	public static void assertRejectedAsInsufficient(ThrowingCallable operation) {
		assertThatThrownBy(operation).isInstanceOf(InsufficientStockException.class);
	}

	public static void assertRejectedAsNotPending(AdjustmentStatus status, ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOfSatisfying(AdjustmentStatusNotAllowedException.class,
						exception -> assertThat(exception.code()).isEqualTo("adjustment.status-not-allowed"))
				.hasMessage("adjustment must be in status PENDING, but was " + status);
	}

	/** Both are the same adjustment, whatever their state. */
	public static void assertSameAdjustment(Adjustment expected, Adjustment actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertAnotherAdjustment(Adjustment unexpected, Adjustment actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

}

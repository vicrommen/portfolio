package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.MovementNotAnExitException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.MovementOfAnotherProductException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.MovementStatusNotAllowedException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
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
		assertCreated(id, productId, change, StockMovementStatus.CONFIRMED, now, actual);
	}

	/** The movement has the given parts and was created at the given moment, waiting for a confirmation. */
	public static void assertCreatedAsPending(StockMovementId id, ProductId productId, QuantityChange change,
			Instant now, StockMovement actual) {
		assertCreated(id, productId, change, StockMovementStatus.PENDING, now, actual);
	}

	private static void assertCreated(StockMovementId id, ProductId productId, QuantityChange change,
			StockMovementStatus status, Instant now, StockMovement actual) {
		assertThat(actual.id()).isEqualTo(id);
		assertThat(actual.productId()).isEqualTo(productId);
		assertThat(actual.change()).isEqualTo(change);
		assertThat(actual.status()).isEqualTo(status);
		assertThat(actual.createdAt().value()).isEqualTo(now);
		assertThat(actual.updatedAt().value()).isEqualTo(now);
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
		assertThat(actual.version()).isEqualTo(expected.version());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt());
	}

	/** The movement is the original one in the given status, updated at the given moment, with every other part as it was. */
	public static void assertChangedTo(StockMovementStatus expected, Instant now, StockMovement original,
			StockMovement actual) {
		assertThat(actual.status()).isEqualTo(expected);
		assertThat(actual.updatedAt().value()).isEqualTo(now);
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.productId()).isEqualTo(original.productId());
		assertThat(actual.change()).isEqualTo(original.change());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
		assertThat(actual.version()).isEqualTo(original.version());
	}

	/** The movement has never been stored. */
	public static void assertHasNoVersion(StockMovement actual) {
		assertThat(actual.version()).isNull();
	}

	/** Both are the same movement, whatever their data: movements are equal by identity. */
	public static void assertSameMovement(StockMovement expected, StockMovement actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertAnotherMovement(StockMovement unexpected, StockMovement actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	/** The movement is rejected because its units enter, and only an exit is allowed. */
	public static void assertRejectedAsNotAnExit(StockMovement movement, ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOfSatisfying(MovementNotAnExitException.class,
						exception -> assertThat(exception.code()).isEqualTo(MovementNotAnExitException.CODE))
				.hasMessage("movement must have a negative change, but was " + movement.change());
	}

	/** The movement is rejected because it is of a product other than the given one. */
	public static void assertRejectedAsOfAnotherProduct(ProductId stockProductId, StockMovement movement,
			ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOfSatisfying(MovementOfAnotherProductException.class,
						exception -> assertThat(exception.code()).isEqualTo(MovementOfAnotherProductException.CODE))
				.hasMessage("movement of product " + movement.productId() + " cannot be applied to the stock of product "
						+ stockProductId);
	}

	/** The movement is rejected because it is not in the required status. */
	public static void assertRejectedAsNotInStatus(StockMovementStatus required, StockMovement movement,
			ThrowingCallable operation) {
		assertThatThrownBy(operation).isInstanceOfSatisfying(MovementStatusNotAllowedException.class, exception -> {
			assertThat(exception.code()).isEqualTo(MovementStatusNotAllowedException.CODE);
			assertThat(exception.status()).isEqualTo(movement.status());
		}).hasMessage("movement must be in status " + required + ", but was " + movement.status());
	}

	public static void assertRejectedAsUpdatedBeforeCreated(UpdatedAt updatedAt, CreatedAt createdAt,
			ThrowingCallable creation) {
		UpdatedAtAssertions.assertRejectedAsBeforeCreation(updatedAt, createdAt, creation);
	}

	public static void assertRejectedAsMissing(String field, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(field, creation);
	}

}

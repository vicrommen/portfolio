package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.InsufficientStockException;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockAlreadyRegisteredException;
import com.vromero.portfolio.inventory_service.stock.domain.StockQuantityLimitExceededException;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockAdjusted;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRegistered;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRenamed;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationCancelled;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationConfirmed;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReserved;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Stock}.
 */
public final class StockAssertions {

	private StockAssertions() {
	}

	/**
	 * The stock is a newly registered one: of the given product, without units and without a version,
	 * created and updated at the given moment.
	 */
	public static void assertRegistered(ProductId productId, ProductName productName, Instant now, Stock actual) {
		assertThat(actual.id()).isEqualTo(productId);
		assertThat(actual.productName()).isEqualTo(productName);
		assertThat(actual.quantity().value()).isZero();
		assertThat(actual.reserved().value()).isZero();
		assertThat(actual.createdAt().value()).isEqualTo(now);
		assertThat(actual.updatedAt().value()).isEqualTo(now);
		assertThat(actual.version()).isNull();
	}

	/**
	 * The stored stock is the one of the product, registered with the expected name: without units, and not
	 * updated since it was created.
	 */
	public static void assertStoredAsRegistered(UUID expectedProductId, String expectedName, Stock actual) {
		assertThat(actual.id().value()).isEqualTo(expectedProductId);
		assertThat(actual.productName().value()).isEqualTo(expectedName);
		assertThat(actual.quantity().value()).isZero();
		assertThat(actual.reserved().value()).isZero();
		assertThat(actual.updatedAt().value()).isEqualTo(actual.createdAt().value());
	}

	/** The result is a change whose event records that the stock was registered, with its data. */
	public static void assertRegisteredEvent(Result<Stock, StockEvent> actual) {
		Stock stock = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(StockRegistered.class);
		StockRegistered event = (StockRegistered) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(stock.id());
		assertThat(event.productName()).isEqualTo(stock.productName());
		assertThat(event.quantity()).isEqualTo(stock.quantity());
		assertThat(event.occurredAt()).isEqualTo(stock.updatedAt().value());
	}

	/** The operation changed nothing: the result is the same instance, without an event. */
	public static void assertUnchanged(Stock original, Result<Stock, StockEvent> actual) {
		assertThat(actual.changed()).isFalse();
		assertThat(actual.value()).isSameAs(original);
		assertThat(actual.event()).isEmpty();
	}

	/** The registration is rejected because the stock is already registered with another product name. */
	public static void assertRejectedAsAlreadyRegistered(Stock stock, ProductName requested,
			ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOfSatisfying(StockAlreadyRegisteredException.class,
						exception -> assertThat(exception.code()).isEqualTo("stock.already-registered"))
				.hasMessage("stock of product " + stock.id() + " is already registered with the name '"
						+ stock.productName() + "', so it cannot be registered with the name '" + requested + "'");
	}

	/**
	 * The result holds the stock with the expected product name, updated at the given moment, and every other
	 * part as in the original stock.
	 */
	public static void assertRenamed(Stock original, ProductName expectedName, Instant now,
			Result<Stock, StockEvent> actual) {
		Stock renamed = actual.value();
		assertThat(renamed.productName()).isEqualTo(expectedName);
		assertThat(renamed.updatedAt().value()).isEqualTo(now);
		assertThat(renamed.id()).isEqualTo(original.id());
		assertThat(renamed.quantity()).isEqualTo(original.quantity());
		assertThat(renamed.reserved()).isEqualTo(original.reserved());
		assertThat(renamed.createdAt()).isEqualTo(original.createdAt());
		assertThat(renamed.version()).isEqualTo(original.version());
	}

	/**
	 * The stored stock has the expected product name, was updated after the original one, in its next version,
	 * and keeps every other part.
	 */
	public static void assertStoredAsRenamed(Stock original, String expectedName, Stock actual) {
		assertThat(actual.productName().value()).isEqualTo(expectedName);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.quantity()).isEqualTo(original.quantity());
		assertThat(actual.reserved()).isEqualTo(original.reserved());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/** The result is a change whose event records the new name of the product. */
	public static void assertRenamedEvent(Result<Stock, StockEvent> actual) {
		Stock stock = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(StockRenamed.class);
		StockRenamed event = (StockRenamed) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(stock.id());
		assertThat(event.productName()).isEqualTo(stock.productName());
		assertThat(event.occurredAt()).isEqualTo(stock.updatedAt().value());
	}

	/**
	 * The result holds the stock with the expected quantity, updated at the moment of the movement, and
	 * every other part as in the original stock.
	 */
	public static void assertAdjusted(Stock original, Quantity expectedQuantity, StockMovement movement,
			Result<Stock, StockEvent> actual) {
		Stock adjusted = actual.value();
		assertThat(adjusted.quantity()).isEqualTo(expectedQuantity);
		assertThat(adjusted.updatedAt().value()).isEqualTo(movement.createdAt().value());
		assertThat(adjusted.id()).isEqualTo(original.id());
		assertThat(adjusted.productName()).isEqualTo(original.productName());
		assertThat(adjusted.reserved()).isEqualTo(original.reserved());
		assertThat(adjusted.createdAt()).isEqualTo(original.createdAt());
		assertThat(adjusted.version()).isEqualTo(original.version());
	}

	/**
	 * The stock was stored as adjusted: with the expected units, updated later and in its next version,
	 * and with every other part as in the original stock.
	 */
	public static void assertStoredAsAdjusted(Stock original, int expectedQuantity, Stock actual) {
		assertThat(actual.quantity().value()).isEqualTo(expectedQuantity);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.productName()).isEqualTo(original.productName());
		assertThat(actual.reserved()).isEqualTo(original.reserved());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/** The result is a change whose event records the movement and the quantity after it. */
	public static void assertAdjustedEvent(StockMovement movement, Result<Stock, StockEvent> actual) {
		Stock stock = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(StockAdjusted.class);
		StockAdjusted event = (StockAdjusted) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(stock.id());
		assertThat(event.movementId()).isEqualTo(movement.id());
		assertThat(event.change()).isEqualTo(movement.change());
		assertThat(event.quantity()).isEqualTo(stock.quantity());
		assertThat(event.occurredAt()).isEqualTo(stock.updatedAt().value());
	}

	/**
	 * The result holds the stock with the expected units reserved, updated at the moment of the movement, and
	 * every other part, also the units in stock, as in the original stock.
	 */
	public static void assertReserved(Stock original, int expectedReserved, StockMovement movement,
			Result<Stock, StockEvent> actual) {
		Stock updated = actual.value();
		assertThat(updated.reserved().value()).isEqualTo(expectedReserved);
		assertThat(updated.updatedAt().value()).isEqualTo(movement.createdAt().value());
		assertThat(updated.id()).isEqualTo(original.id());
		assertThat(updated.productName()).isEqualTo(original.productName());
		assertThat(updated.quantity()).isEqualTo(original.quantity());
		assertThat(updated.createdAt()).isEqualTo(original.createdAt());
		assertThat(updated.version()).isEqualTo(original.version());
	}

	/** The result is a change whose event records the movement and the units reserved after it. */
	public static void assertReservedEvent(StockMovement movement, Result<Stock, StockEvent> actual) {
		Stock stock = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(StockReserved.class);
		StockReserved event = (StockReserved) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(stock.id());
		assertThat(event.movementId()).isEqualTo(movement.id());
		assertThat(event.change()).isEqualTo(movement.change());
		assertThat(event.reserved()).isEqualTo(stock.reserved());
		assertThat(event.occurredAt()).isEqualTo(stock.updatedAt().value());
	}

	/**
	 * The result holds the stock with the expected units in stock and reserved, updated at the given moment, and
	 * every other part as in the original stock.
	 */
	public static void assertConfirmed(Stock original, int expectedQuantity, int expectedReserved, Instant now,
			Result<Stock, StockEvent> actual) {
		assertUpdated(original, expectedQuantity, expectedReserved, now, actual);
	}

	private static void assertUpdated(Stock original, int expectedQuantity, int expectedReserved, Instant now,
			Result<Stock, StockEvent> actual) {
		Stock updated = actual.value();
		assertThat(updated.quantity().value()).isEqualTo(expectedQuantity);
		assertThat(updated.reserved().value()).isEqualTo(expectedReserved);
		assertThat(updated.updatedAt().value()).isEqualTo(now);
		assertThat(updated.id()).isEqualTo(original.id());
		assertThat(updated.productName()).isEqualTo(original.productName());
		assertThat(updated.createdAt()).isEqualTo(original.createdAt());
		assertThat(updated.version()).isEqualTo(original.version());
	}

	/** The result is a change whose event records the movement and the units in stock and reserved after it. */
	public static void assertReservationConfirmedEvent(StockMovement movement, Result<Stock, StockEvent> actual) {
		Stock stock = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(StockReservationConfirmed.class);
		StockReservationConfirmed event = (StockReservationConfirmed) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(stock.id());
		assertThat(event.movementId()).isEqualTo(movement.id());
		assertThat(event.change()).isEqualTo(movement.change());
		assertThat(event.quantity()).isEqualTo(stock.quantity());
		assertThat(event.reserved()).isEqualTo(stock.reserved());
		assertThat(event.occurredAt()).isEqualTo(stock.updatedAt().value());
	}

	/**
	 * The result holds the stock with the expected units reserved, updated at the given moment, and every other
	 * part, also the units in stock, as in the original stock.
	 */
	public static void assertCancelled(Stock original, int expectedReserved, Instant now,
			Result<Stock, StockEvent> actual) {
		assertUpdated(original, original.quantity().value(), expectedReserved, now, actual);
	}

	/** The result is a change whose event records the cancelled movement and the units reserved after it. */
	public static void assertReservationCancelledEvent(StockMovement movement, Result<Stock, StockEvent> actual) {
		Stock stock = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(StockReservationCancelled.class);
		StockReservationCancelled event = (StockReservationCancelled) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(stock.id());
		assertThat(event.movementId()).isEqualTo(movement.id());
		assertThat(event.change()).isEqualTo(movement.change());
		assertThat(event.reserved()).isEqualTo(stock.reserved());
		assertThat(event.occurredAt()).isEqualTo(stock.updatedAt().value());
	}

	/** The operation is rejected because the movement is of a product other than the one of the stock. */
	public static void assertRejectedAsMovementOfAnotherProduct(Stock stock, StockMovement movement,
			ThrowingCallable operation) {
		StockMovementAssertions.assertRejectedAsOfAnotherProduct(stock.id(), movement, operation);
	}

	/** The operation is rejected because the stock has fewer units available than those that leave. */
	public static void assertRejectedAsInsufficient(Stock stock, StockMovement movement,
			ThrowingCallable operation) {
		assertThatThrownBy(operation).isInstanceOfSatisfying(InsufficientStockException.class, exception -> {
			assertThat(exception.code()).isEqualTo(InsufficientStockException.CODE);
			assertThat(exception.productId()).isEqualTo(stock.id());
			assertThat(exception.available()).isEqualTo(stock.available());
			assertThat(exception.change()).isEqualTo(movement.change());
		}).hasMessage("stock of product " + stock.id() + " has " + stock.available()
				+ " units, so it cannot be changed by " + movement.change());
	}

	/** The operation is rejected because more units enter than the stock can hold. */
	public static void assertRejectedAsLimitExceeded(Stock stock, StockMovement movement,
			ThrowingCallable operation) {
		assertThatThrownBy(operation)
				.isInstanceOfSatisfying(StockQuantityLimitExceededException.class,
						exception -> assertThat(exception.code()).isEqualTo("stock.quantity-limit-exceeded"))
				.hasMessage("stock of product " + stock.id() + " has " + stock.quantity()
						+ " units, so it cannot be changed by " + movement.change() + ": the maximum is 2147483647");
	}

	public static void assertHasQuantity(Quantity expected, Stock actual) {
		assertThat(actual.quantity()).isEqualTo(expected);
	}

	/** Both are the same stock, whatever their state: aggregates are equal by identity. */
	public static void assertSameStock(Stock expected, Stock actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertAnotherStock(Stock unexpected, Stock actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	/**
	 * Both stocks have every part equal, including the version. Stocks are equal by id, so
	 * {@link #assertSameStock} does not compare their state; this does, for example, to check that a
	 * stock is rebuilt from persistence as it was stored.
	 */
	public static void assertSameState(Stock expected, Stock actual) {
		assertThat(actual.id()).isEqualTo(expected.id());
		assertThat(actual.productName()).isEqualTo(expected.productName());
		assertThat(actual.quantity()).isEqualTo(expected.quantity());
		assertThat(actual.reserved()).isEqualTo(expected.reserved());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt());
		assertThat(actual.version()).isEqualTo(expected.version());
	}

	public static void assertHasNoVersion(Stock actual) {
		assertThat(actual.version()).isNull();
	}

	public static void assertRejectedAsMissing(String field, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(field, creation);
	}

	public static void assertRejectedAsUpdatedBeforeCreated(UpdatedAt updatedAt, CreatedAt createdAt,
			ThrowingCallable creation) {
		UpdatedAtAssertions.assertRejectedAsBeforeCreation(updatedAt, createdAt, creation);
	}

}

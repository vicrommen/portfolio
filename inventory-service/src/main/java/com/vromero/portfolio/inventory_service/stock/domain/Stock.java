package com.vromero.portfolio.inventory_service.stock.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockAdjusted;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRegistered;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRenamed;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationCancelled;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationConfirmed;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReserved;
import com.vromero.portfolio.inventory_service.stock.domain.movement.MovementNotAnExitException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.MovementOfAnotherProductException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.MovementStatusNotAllowedException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Aggregate;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Units of a product in stock: the root of the stock aggregate.
 * <p>
 * There is one stock per product, so it is identified by the id of the product.
 * <p>
 * Immutable: every change returns a new instance. New stocks are registered with {@link #register};
 * the canonical constructor only rebuilds an existing stock (for example, from persistence). Both
 * validate it, so an invalid stock cannot exist.
 * <p>
 * Invariants:
 * <ul>
 * <li>Every part is mandatory except the version.</li>
 * <li>The units reserved are not more than the units in stock, as validated by {@link ReservedQuantity}.</li>
 * <li>The last update is not before the creation, as validated by {@link UpdatedAt}.</li>
 * <li>The version is {@code null} until the stock is stored. The stock carries it without comparing
 * or incrementing it: new stocks have none, every other operation keeps it, and the persistence adapters set
 * the stored one (ADR-0036).</li>
 * </ul>
 * Stocks are equal by identity: two instances with the same id are the same stock, whatever their
 * state.
 */
@RecordBuilder
public record Stock(ProductId id, ProductName productName, Quantity quantity, ReservedQuantity reserved,
		CreatedAt createdAt, UpdatedAt updatedAt, Version version)
		implements Aggregate<ProductId>, StockBuilder.With {

	private static final String PRODUCT_ID = "productId";
	private static final String PRODUCT_NAME = "productName";
	private static final String QUANTITY = "quantity";
	private static final String RESERVED = "reserved";
	private static final String CREATED_AT = "createdAt";
	private static final String UPDATED_AT = "updatedAt";
	private static final String MOVEMENT = "movement";

	public Stock {
		requireNonNull(ValueUtils.of(PRODUCT_ID, id));
		requireNonNull(ValueUtils.of(PRODUCT_NAME, productName));
		requireNonNull(ValueUtils.of(QUANTITY, quantity));
		requireNonNull(ValueUtils.of(RESERVED, reserved));
		requireNonNull(ValueUtils.of(CREATED_AT, createdAt));
		requireNonNull(ValueUtils.of(UPDATED_AT, updatedAt));
		reserved.validateNotAbove(quantity);
		updatedAt.validateNotBefore(createdAt);
	}

	/**
	 * Registers the stock of a product, without units and without a version. It is created and updated
	 * at the current moment of the clock, read once so that both moments are the same. Emits
	 * {@link StockRegistered}.
	 * <p>
	 * It does not know whether the product already has a stock: registering the same product again
	 * returns another instance of the same stock, without units, so the caller has to store it only if
	 * there is none, and call {@link #registerAgain} on the stock that exists.
	 */
	public static Result<Stock, StockEvent> register(ProductId productId, ProductName productName, Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		CreatedAt createdAt = CreatedAt.now(clock);
		UpdatedAt updatedAt = UpdatedAt.of(createdAt.value(), clock);
		Stock stock = new Stock(productId, productName, Quantity.zero(), ReservedQuantity.zero(), createdAt,
				updatedAt, null);
		return Result.changed(stock, StockRegistered.of(stock));
	}

	/**
	 * Answers a repeated registration of the product of this stock, which already exists. With the same
	 * product name it changes nothing, so a registration can be retried: the stock keeps its units.
	 *
	 * @throws StockAlreadyRegisteredException if the product name is another one
	 */
	public Result<Stock, StockEvent> registerAgain(ProductName productName) {
		requireNonNull(ValueUtils.of(PRODUCT_NAME, productName));
		if (!this.productName.equals(productName)) {
			throw new StockAlreadyRegisteredException(id, this.productName, productName);
		}
		return Result.unchanged(this);
	}

	/**
	 * Changes the name of the product of this stock, because the product was renamed, and updates the stock at
	 * the current moment of the clock. Emits {@link StockRenamed}. With the name it already has, it changes
	 * nothing.
	 * <p>
	 * The stock keeps the version it was loaded with, and persistence rejects it if it was changed in between.
	 */
	public Result<Stock, StockEvent> rename(ProductName newProductName, Clock clock) {
		requireNonNull(ValueUtils.of(PRODUCT_NAME, newProductName));
		Objects.requireNonNull(clock, "clock must not be null");
		if (productName.equals(newProductName)) {
			return Result.unchanged(this);
		}
		Stock renamed = with(stock -> stock.productName(newProductName)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(renamed, StockRenamed.of(renamed));
	}

	/** The units that can be taken from the stock: those it has without the reserved ones. */
	public AvailableQuantity available() {
		return AvailableQuantity.of(quantity, reserved);
	}

	/**
	 * Adjusts the units in stock by the given movement, which adds the units that enter and removes
	 * those that leave, and updates the stock at the moment of the movement. The reserved units do not
	 * change. Emits {@link StockAdjusted}. The caller stores the movement together with the stock.
	 * <p>
	 * The movement is relative, so it does not depend on the quantity that the caller read: the stock
	 * keeps the version it was loaded with, and persistence rejects it if it was changed in between.
	 * <p>
	 * Not idempotent: the stock does not know the movements already applied to it, so the caller has to
	 * check by its id that the movement is new.
	 *
	 * @throws MovementOfAnotherProductException if the movement is of another product
	 * @throws MovementStatusNotAllowedException if the movement is not confirmed
	 * @throws InsufficientStockException if more units leave than the stock has available: the
	 * reserved ones cannot leave
	 * @throws StockQuantityLimitExceededException if more units enter than the stock can hold
	 */
	public Result<Stock, StockEvent> adjust(StockMovement movement) {
		requireNonNull(ValueUtils.of(MOVEMENT, movement));
		movement.validateOfProduct(id);
		movement.validateStatus(StockMovementStatus.CONFIRMED);
		validateAvailable(movement);
		if (quantity.isExceededBy(movement.change())) {
			throw new StockQuantityLimitExceededException(id, quantity, movement.change());
		}
		Quantity adjustedQuantity = quantity.apply(movement.change());
		Stock adjusted = with(stock -> stock.quantity(adjustedQuantity)
				.updatedAt(UpdatedAt.of(movement.createdAt())));
		return Result.changed(adjusted, StockAdjusted.of(adjusted, movement));
	}

	/**
	 * Reserves the units of the given pending movement: they stay in stock, but are no longer available, until
	 * the movement is confirmed or cancelled. Updates the stock at the moment of the movement and emits
	 * {@link StockReserved}. The caller stores the movement together with the stock.
	 * <p>
	 * Not idempotent, like {@link #adjust}: the caller has to check by its id that the movement is new.
	 *
	 * @throws MovementOfAnotherProductException if the movement is of another product
	 * @throws MovementStatusNotAllowedException if the movement is not pending
	 * @throws MovementNotAnExitException if the units of the movement enter: only those that leave are reserved
	 * @throws InsufficientStockException if the movement has more units than the stock has available
	 */
	public Result<Stock, StockEvent> reserve(StockMovement movement) {
		requireNonNull(ValueUtils.of(MOVEMENT, movement));
		movement.validatePendingExitOf(id);
		validateAvailable(movement);
		ReservedQuantity newReserved = reserved.reserve(movement.change());
		Stock updated = with(stock -> stock.reserved(newReserved)
				.updatedAt(UpdatedAt.of(movement.createdAt())));
		return Result.changed(updated, StockReserved.of(updated, movement));
	}

	/**
	 * Confirms the given pending movement, whose units were reserved before: they leave the stock, so they are
	 * neither in it nor reserved any more, and the available ones do not change. Updates the stock at the
	 * current moment of the clock, since the movement only knows when it was reserved, and emits
	 * {@link StockReservationConfirmed}. The caller stores the confirmed movement
	 * ({@link StockMovement#confirm}) together with the stock.
	 * <p>
	 * It does not check that there are units available: those of the movement were set apart for it.
	 *
	 * @throws MovementOfAnotherProductException if the movement is of another product
	 * @throws MovementStatusNotAllowedException if the movement is not pending
	 * @throws MovementNotAnExitException if the units of the movement enter: they cannot have been reserved
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the movement has more units than
	 * the reserved ones
	 */
	public Result<Stock, StockEvent> confirm(StockMovement movement, Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		requireNonNull(ValueUtils.of(MOVEMENT, movement));
		movement.validatePendingExitOf(id);
		ReservedQuantity newReserved = reserved.release(movement.change());
		Quantity newQuantity = quantity.apply(movement.change());
		Stock updated = with(stock -> stock.quantity(newQuantity)
				.reserved(newReserved)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(updated, StockReservationConfirmed.of(updated, movement));
	}

	/**
	 * Cancels the given pending movement, whose units were reserved before: they stay in stock and are available
	 * again. Updates the stock at the current moment of the clock, like {@link #confirm}, and emits
	 * {@link StockReservationCancelled}. The caller stores the cancelled movement
	 * ({@link StockMovement#cancel}) together with the stock.
	 *
	 * @throws MovementOfAnotherProductException if the movement is of another product
	 * @throws MovementStatusNotAllowedException if the movement is not pending
	 * @throws MovementNotAnExitException if the units of the movement enter: they cannot have been reserved
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the movement has more units than
	 * the reserved ones
	 */
	public Result<Stock, StockEvent> cancel(StockMovement movement, Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		requireNonNull(ValueUtils.of(MOVEMENT, movement));
		movement.validatePendingExitOf(id);
		ReservedQuantity newReserved = reserved.release(movement.change());
		Stock updated = with(stock -> stock.reserved(newReserved)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(updated, StockReservationCancelled.of(updated, movement));
	}

	private void validateAvailable(StockMovement movement) {
		if (!available().covers(movement.change())) {
			throw new InsufficientStockException(id, available(), movement.change());
		}
	}

	@Override
	public boolean equals(Object other) {
		return this == other || (other instanceof Stock stock && id.equals(stock.id));
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

}

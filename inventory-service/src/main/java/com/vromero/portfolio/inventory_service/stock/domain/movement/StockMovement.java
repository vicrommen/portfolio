package com.vromero.portfolio.inventory_service.stock.domain.movement;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * Units of a product that entered or left its stock: an entity of the {@link Stock} aggregate, which
 * applies it with {@link Stock#adjust} or {@link Stock#reserve}, so that the recorded units are always the applied ones.
 * <p>
 * The stock does not hold its movements: they grow without limit and none of its rules needs them, so
 * they are stored apart. A movement is not an aggregate: it has no version and emits no events, since
 * the event of the stock already records it.
 * <p>
 * Immutable, and never changed once created: a mistake is corrected with another movement. Every part
 * is mandatory.
 * <p>
 * Movements are equal by identity, which is the product and the id: an operation on several products
 * makes one movement per product, all of them with the same id. Two movements of the same units are
 * different facts.
 */
public record StockMovement(StockMovementId id, ProductId productId, QuantityChange change,
		StockMovementStatus status, CreatedAt createdAt) {

	private static final String MOVEMENT_ID = "movementId";
	private static final String PRODUCT_ID = "productId";
	private static final String CHANGE = "change";
	private static final String STATUS = "status";
	private static final String CREATED_AT = "createdAt";

	/** Rebuilds an existing movement (for example, from persistence). */
	public StockMovement {
		requireNonNull(ValueUtils.of(MOVEMENT_ID, id));
		requireNonNull(ValueUtils.of(PRODUCT_ID, productId));
		requireNonNull(ValueUtils.of(CHANGE, change));
		requireNonNull(ValueUtils.of(STATUS, status));
		requireNonNull(ValueUtils.of(CREATED_AT, createdAt));
	}

	/**
	 * A new movement of units that enter or leave the stock now, without waiting for a confirmation: it is
	 * created already confirmed, at the current moment of the clock.
	 */
	public static StockMovement confirmed(StockMovementId id, ProductId productId, QuantityChange change,
			Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		return new StockMovement(id, productId, change, StockMovementStatus.CONFIRMED, CreatedAt.now(clock));
	}

	/**
	 * A new movement of units that will leave the stock once it is confirmed, and are only reserved until then
	 * ({@link Stock#reserve}). It is created pending, at the current moment of the clock.
	 */
	public static StockMovement pending(StockMovementId id, ProductId productId, QuantityChange change,
			Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		return new StockMovement(id, productId, change, StockMovementStatus.PENDING, CreatedAt.now(clock));
	}

	/**
	 * Rejects this movement if it is not of the given product. The stock calls it before applying the movement.
	 *
	 * @throws MovementOfAnotherProductException if the movement is of another product
	 */
	public void validateOfProduct(ProductId stockProductId) {
		if (!productId.equals(stockProductId)) {
			throw new MovementOfAnotherProductException(stockProductId, productId);
		}
	}

	/**
	 * Rejects this movement if it is not in the given status. The stock calls it before applying the movement.
	 *
	 * @throws MovementStatusNotAllowedException if the movement is in another status
	 */
	public void validateStatus(StockMovementStatus required) {
		if (status != required) {
			throw new MovementStatusNotAllowedException(status, required);
		}
	}

	/**
	 * Rejects this movement if its units enter the stock instead of leaving it. The stock calls it before
	 * applying a movement that can only be an exit.
	 *
	 * @throws MovementNotAnExitException if the units enter
	 */
	public void validateIsExit() {
		if (!change.isExit()) {
			throw new MovementNotAnExitException(change);
		}
	}

	/**
	 * Rejects this movement if it is not a pending exit of the given product: the only one whose units can be
	 * reserved, or have been.
	 *
	 * @throws MovementOfAnotherProductException if the movement is of another product
	 * @throws MovementStatusNotAllowedException if the movement is not pending
	 * @throws MovementNotAnExitException if the units enter
	 */
	public void validatePendingExitOf(ProductId stockProductId) {
		validateOfProduct(stockProductId);
		validateStatus(StockMovementStatus.PENDING);
		validateIsExit();
	}

	@Override
	public boolean equals(Object other) {
		return this == other || (other instanceof StockMovement movement && id.equals(movement.id)
				&& productId.equals(movement.productId));
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, productId);
	}

}

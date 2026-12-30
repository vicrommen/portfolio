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
 * applies it with {@link Stock#adjust}, so that the recorded units are always the applied ones.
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

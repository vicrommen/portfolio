package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementStatus;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Creates {@link StockMovement} instances for tests, rebuilt through the canonical constructor from
 * the mothers of its parts. Each {@code withX} method returns the given movement with a single part
 * changed, for scenarios about that part.
 */
public final class StockMovementMother {

	private StockMovementMother() {
	}

	/** A confirmed movement of some units of a product, created now and never stored. */
	public static StockMovement random() {
		return new StockMovement(StockMovementIdMother.random(), ProductIdMother.random(),
				QuantityChangeMother.random(), StockMovementStatus.CONFIRMED,
				CreatedAtMother.at(InstantMother.now()), UpdatedAtMother.at(InstantMother.now()), null);
	}

	/** A confirmed movement of the product of the given stock, created now. */
	public static StockMovement of(Stock stock, QuantityChange change) {
		return withChange(withProductId(random(), stock.id()), change);
	}

	/** A pending movement of the given units of the product of the given stock, which would leave it. */
	public static StockMovement pendingExitOf(Stock stock, int units) {
		return withStatus(of(stock, QuantityChangeMother.exitOf(units)), StockMovementStatus.PENDING);
	}

	public static StockMovement withId(StockMovement movement, StockMovementId id) {
		return new StockMovement(id, movement.productId(), movement.change(), movement.status(),
				movement.createdAt(), movement.updatedAt(), movement.version());
	}

	public static StockMovement withProductId(StockMovement movement, ProductId productId) {
		return new StockMovement(movement.id(), productId, movement.change(), movement.status(),
				movement.createdAt(), movement.updatedAt(), movement.version());
	}

	public static StockMovement withChange(StockMovement movement, QuantityChange change) {
		return new StockMovement(movement.id(), movement.productId(), change, movement.status(),
				movement.createdAt(), movement.updatedAt(), movement.version());
	}

	public static StockMovement withStatus(StockMovement movement, StockMovementStatus status) {
		return new StockMovement(movement.id(), movement.productId(), movement.change(), status,
				movement.createdAt(), movement.updatedAt(), movement.version());
	}

	public static StockMovement withCreatedAt(StockMovement movement, CreatedAt createdAt) {
		return new StockMovement(movement.id(), movement.productId(), movement.change(), movement.status(),
				createdAt, movement.updatedAt(), movement.version());
	}

	public static StockMovement withUpdatedAt(StockMovement movement, UpdatedAt updatedAt) {
		return new StockMovement(movement.id(), movement.productId(), movement.change(), movement.status(),
				movement.createdAt(), updatedAt, movement.version());
	}

	public static StockMovement withVersion(StockMovement movement, Version version) {
		return new StockMovement(movement.id(), movement.productId(), movement.change(), movement.status(),
				movement.createdAt(), movement.updatedAt(), version);
	}

}

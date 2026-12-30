package com.vromero.portfolio.inventory_service.adjustment.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Aggregate;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * A single operation that changes the units of the stocks of several products, all of them or none. It is the
 * only way to change them.
 * <p>
 * Immutable: every change returns a new instance. New adjustments are created with {@link #adjust} and
 * {@link #reserve}; the canonical constructor only rebuilds an existing one, with its stocks as they are now
 * (for example, from persistence).
 * <p>
 * Invariants:
 * <ul>
 * <li>Every part is mandatory except the version.</li>
 * <li>There is at least one change, and every product with a change has its stock.</li>
 * <li>The last update is not before the creation, as validated by {@link UpdatedAt}.</li>
 * <li>The version is {@code null} until the adjustment is stored. It is only carried, never compared or
 * incremented here (ADR-0036).</li>
 * </ul>
 * <p>
 * Adjustments are equal by identity: two instances with the same id are the same adjustment, whatever their
 * state.
 *
 * @param changes the change of each product: positive when units enter, negative when they leave
 * @param stocks the stocks of those products
 */
@RecordBuilder
public record Adjustment(AdjustmentId id, AdjustmentStatus status, Map<ProductId, QuantityChange> changes,
		List<AdjustedStock> stocks, CreatedAt createdAt, UpdatedAt updatedAt, Version version)
		implements Aggregate<AdjustmentId>, AdjustmentBuilder.With {

	private static final String ADJUSTMENT_ID = "adjustmentId";
	private static final String STATUS = "status";
	private static final String CHANGES = "changes";
	private static final String STOCKS = "stocks";
	private static final String CREATED_AT = "createdAt";
	private static final String UPDATED_AT = "updatedAt";

	public Adjustment {
		requireNonNull(ValueUtils.of(ADJUSTMENT_ID, id));
		requireNonNull(ValueUtils.of(STATUS, status));
		requireNonNull(ValueUtils.of(CHANGES, changes));
		requireNonNull(ValueUtils.of(STOCKS, stocks));
		requireNonNull(ValueUtils.of(CREATED_AT, createdAt));
		requireNonNull(ValueUtils.of(UPDATED_AT, updatedAt));
		Lists.requireNotEmpty(ValueUtils.of(CHANGES, new ArrayList<>(changes.keySet())));
		changes = Map.copyOf(changes);
		stocks = List.copyOf(stocks);
		validateEveryProductHasStock(changes.keySet(), stocks);
		updatedAt.validateNotBefore(createdAt);
	}

	/**
	 * Changes the units in the stocks at once, without waiting for any confirmation: the adjustment is created
	 * confirmed, at the current moment of the clock.
	 *
	 * @throws StockNotFoundException if any product has no stock
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.InsufficientStockException if more
	 * units of a product leave than the available ones
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.StockQuantityLimitExceededException if
	 * more units of a product enter than its stock can hold
	 */
	public static Adjustment adjust(AdjustmentId id, Map<ProductId, QuantityChange> changes, List<Stock> stocks,
			Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		return create(id, AdjustmentStatus.CONFIRMED, changes, stocks, AdjustedStock::adjust, clock);
	}

	/**
	 * Reserves the units that leave the stocks: they are no longer available, but stay in stock until the
	 * adjustment is confirmed or cancelled. It is created pending, at the current moment of the clock.
	 *
	 * @throws StockNotFoundException if any product has no stock
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.movement.MovementNotAnExitException if
	 * the units of a product enter
	 * @throws com.vromero.portfolio.inventory_service.stock.domain.InsufficientStockException if there are
	 * more units of a product than the available ones
	 */
	public static Adjustment reserve(AdjustmentId id, Map<ProductId, QuantityChange> changes, List<Stock> stocks,
			Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		return create(id, AdjustmentStatus.PENDING, changes, stocks, AdjustedStock::reserve, clock);
	}

	/**
	 * Takes the reserved units from the stocks, and updates the adjustment at the current moment of the clock.
	 *
	 * @throws AdjustmentStatusNotAllowedException if the adjustment is not pending
	 */
	public Adjustment confirm(Clock clock) {
		return leavePendingTo(AdjustmentStatus.CONFIRMED, AdjustedStock::confirm, clock);
	}

	/**
	 * Makes the reserved units available again, and updates the adjustment at the current moment of the clock.
	 *
	 * @throws AdjustmentStatusNotAllowedException if the adjustment is not pending
	 */
	public Adjustment cancel(Clock clock) {
		return leavePendingTo(AdjustmentStatus.CANCELLED, AdjustedStock::cancel, clock);
	}

	private static Adjustment create(AdjustmentId id, AdjustmentStatus status,
			Map<ProductId, QuantityChange> changes, List<Stock> stocks,
			BiFunction<AdjustedStock, QuantityChange, AdjustedStock> operation, Clock clock) {
		CreatedAt createdAt = CreatedAt.now(clock);
		Adjustment unapplied = new Adjustment(id, status, changes, stocks.stream().map(AdjustedStock::of).toList(),
				createdAt, UpdatedAt.of(createdAt), null);
		return unapplied.with(adjustment -> adjustment.stocks(unapplied.changeStocks(operation)));
	}

	private Adjustment leavePendingTo(AdjustmentStatus newStatus,
			BiFunction<AdjustedStock, QuantityChange, AdjustedStock> operation, Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		if (status != AdjustmentStatus.PENDING) {
			throw new AdjustmentStatusNotAllowedException(status, AdjustmentStatus.PENDING);
		}
		return with(adjustment -> adjustment.status(newStatus)
				.stocks(changeStocks(operation))
				.updatedAt(UpdatedAt.now(clock)));
	}

	/** The stocks after applying the operation to each one, with the change of its product. */
	private List<AdjustedStock> changeStocks(BiFunction<AdjustedStock, QuantityChange, AdjustedStock> operation) {
		return stocks.stream()
				.map(stock -> operation.apply(stock, changes.get(stock.productId())))
				.toList();
	}

	private static void validateEveryProductHasStock(Set<ProductId> productIds, List<AdjustedStock> stocks) {
		Set<ProductId> missing = new LinkedHashSet<>(productIds);
		stocks.forEach(stock -> missing.remove(stock.productId()));
		if (!missing.isEmpty()) {
			throw new StockNotFoundException(missing);
		}
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof Adjustment that && id.equals(that.id);
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

}

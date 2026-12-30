package com.vromero.portfolio.inventory_service.adjustment.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.util.ArrayList;
import java.util.Map;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * A single operation that changes the units of the stocks of several products, all of them or none.
 * <p>
 * Invariants: every part is mandatory, and there is at least one change.
 * <p>
 * Adjustments are equal by identity: two instances with the same id are the same adjustment, whatever their
 * state.
 *
 * @param changes the change of each product: positive when units enter, negative when they leave
 */
public record Adjustment(AdjustmentId id, AdjustmentStatus status, Map<ProductId, QuantityChange> changes) {

	private static final String ADJUSTMENT_ID = "adjustmentId";
	private static final String STATUS = "status";
	private static final String CHANGES = "changes";

	public Adjustment {
		requireNonNull(ValueUtils.of(ADJUSTMENT_ID, id));
		requireNonNull(ValueUtils.of(STATUS, status));
		requireNonNull(ValueUtils.of(CHANGES, changes));
		Lists.requireNotEmpty(ValueUtils.of(CHANGES, new ArrayList<>(changes.keySet())));
		changes = Map.copyOf(changes);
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

package com.vromero.portfolio.inventory_service.stock.domain.movement;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Identifier of a movement among those of its product. The movements of an operation on several products
 * share it, so a movement is identified by its product and this id. It is chosen by the client that requests the movement, so that
 * a repeated request can be told from another movement of the same units: it is never generated here.
 * Validation and equality are defined by {@link Id}.
 */
@ValueObjectName("movementId")
public final class StockMovementId extends Id {

	private StockMovementId(UUID value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static StockMovementId of(UUID value) {
		return ValueUtils.ofNullable(value, StockMovementId::new);
	}

}

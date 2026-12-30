package com.vromero.portfolio.inventory_service.adjustment.domain;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Identifier of an adjustment. It is chosen by whoever requests the adjustment, so that a repeated request can
 * be told from another adjustment of the same units: it is never generated here. Validation and equality are
 * defined by {@link Id}.
 */
@ValueObjectName("adjustmentId")
public final class AdjustmentId extends Id {

	private AdjustmentId(UUID value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static AdjustmentId of(UUID value) {
		return ValueUtils.ofNullable(value, AdjustmentId::new);
	}

}

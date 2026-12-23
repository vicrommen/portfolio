package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import java.time.Instant;

import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Creates {@link UpdatedAt} instances and moment inputs for tests. Moments and the clock come from the
 * shared {@link InstantMother}, so they do not depend on when tests run.
 */
public final class UpdatedAtMother {

	private UpdatedAtMother() {
	}

	public static UpdatedAt random() {
		return UpdatedAt.of(InstantMother.past(), InstantMother.fixedClock());
	}

	public static UpdatedAt at(Instant value) {
		return UpdatedAt.of(value, InstantMother.fixedClock());
	}

}

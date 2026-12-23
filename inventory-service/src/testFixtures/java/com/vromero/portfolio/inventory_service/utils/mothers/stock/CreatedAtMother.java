package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import java.time.Instant;

import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

/**
 * Creates {@link CreatedAt} instances and moment inputs for tests. Moments and the clock come from the
 * shared {@link InstantMother}, so they do not depend on when tests run.
 */
public final class CreatedAtMother {

	private CreatedAtMother() {
	}

	public static CreatedAt random() {
		return CreatedAt.of(InstantMother.past(), InstantMother.fixedClock());
	}

	public static CreatedAt at(Instant value) {
		return CreatedAt.of(value, InstantMother.fixedClock());
	}

}

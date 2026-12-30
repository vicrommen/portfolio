package com.vromero.portfolio.inventory_service.adjustment.domain;

import java.util.Optional;

/**
 * Read port for {@link Adjustment} aggregates (ADR-0035). Implemented in infrastructure. Writes go through
 * {@link AdjustmentRepository}.
 */
public interface AdjustmentQueryRepository {

	/** The adjustment with its stocks as they are now, or empty if it is not stored. Nothing is locked. */
	Optional<Adjustment> findById(AdjustmentId id);

	/**
	 * The adjustment with its stocks as they are now, or empty if it is not stored. The adjustment is locked
	 * first, and then its stocks, sorted by the id of their product, until the transaction of the caller ends:
	 * another transaction that asks for any of them waits, and then gets them as the first one left them. It
	 * fails if the caller has no transaction, since nothing would be locked.
	 */
	Optional<Adjustment> findByIdForUpdate(AdjustmentId id);

}

package com.vromero.portfolio.inventory_service.adjustment.domain;

/**
 * Write port for {@link Adjustment} aggregates (ADR-0035). Implemented in infrastructure. Reads go through
 * {@link AdjustmentQueryRepository}.
 */
public interface AdjustmentRepository {

	/**
	 * Stores the adjustment together with the units of its stocks, and returns it as stored, with its new
	 * version (ADR-0036). An adjustment without a version is stored as a new one; any other replaces the stored
	 * one.
	 * <p>
	 * The units of the stocks replace the stored ones, whatever they are, so the stocks must have been locked,
	 * in the current transaction, when they were loaded. It fails if the caller has no transaction, since
	 * nothing would be locked.
	 * <p>
	 * If the adjustment is not at its stored version, or it has no version and there is one stored with its id,
	 * it fails with the exception of the persistence technology.
	 */
	Adjustment save(Adjustment adjustment);

}

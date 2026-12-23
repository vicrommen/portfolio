package com.vromero.portfolio.inventory_service.stock.domain;

/**
 * Write port for {@link Stock} aggregates (ADR-0035). Implemented in infrastructure. Reads go through
 * {@link StockQueryRepository}.
 */
public interface StockRepository {

	/**
	 * Stores the stock and returns it as stored, with its new version (ADR-0036). A stock without a
	 * version is stored as a new one; any other stock replaces the stored one. Its movements are not
	 * stored with it.
	 * <p>
	 * If the stock is not at its stored version (another operation changed it since it was loaded, the
	 * product already has a stored stock while this one has no version, or it is not stored while this
	 * one has a version), it fails with the exception of the persistence technology.
	 */
	Stock save(Stock stock);

}

package com.vromero.portfolio.inventory_service.stock.domain;

import java.util.List;
import java.util.Optional;

/**
 * Write port for {@link Stock} aggregates (ADR-0035). Implemented in infrastructure. Reads go through
 * {@link StockQueryRepository}.
 */
public interface StockRepository {

	/** Stores a single stock, as {@link #saveAll} does. */
	default Stock save(Stock stock) {
		return saveAll(List.of(stock)).getFirst();
	}

	/**
	 * Stores the stocks, all of them or none, and returns them as stored, with their new versions (ADR-0036) and
	 * in the same order. A stock without a version is stored as a new one; any other stock replaces the stored
	 * one. Its movements are not stored with it.
	 * <p>
	 * If any stock is not at its stored version (another operation changed it since it was loaded, the
	 * product already has a stored stock while this one has no version, or it is not stored while this
	 * one has a version), it fails with the exception of the persistence technology.
	 */
	List<Stock> saveAll(List<Stock> stocks);

	/**
	 * Stores a stock that has never been stored, unless its product already has one. If another
	 * transaction is storing the stock of the same product, waits until it ends.
	 *
	 * @return the stock as stored, with its version, or empty if the product already has a stock, which is
	 * left as it is
	 */
	Optional<Stock> saveIfAbsent(Stock stock);

}

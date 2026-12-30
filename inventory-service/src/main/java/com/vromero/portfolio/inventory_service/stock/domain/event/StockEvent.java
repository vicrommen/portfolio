package com.vromero.portfolio.inventory_service.stock.domain.event;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/**
 * Event emitted by the {@link Stock} aggregate. Each event is a record with its own data; the
 * interface is sealed, so a {@code switch} over the events of a stock is exhaustive.
 */
public sealed interface StockEvent extends DomainEvent
		permits StockRegistered, StockRenamed, StockAdjusted, StockReserved, StockReservationConfirmed,
		StockReservationCancelled {

	/** The product whose stock the event is about, which identifies the stock. */
	ProductId productId();

}

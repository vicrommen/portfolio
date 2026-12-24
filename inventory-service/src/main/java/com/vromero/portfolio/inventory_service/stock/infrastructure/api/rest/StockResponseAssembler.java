package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest;

import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;

/**
 * Builds the response of a stock from the aggregate, so that every controller answers a stock in the
 * same way. The version is not converted: it is never in the body (ADR-0048).
 */
public final class StockResponseAssembler {

	private StockResponseAssembler() {
	}

	public static StockResponse toResponse(Stock stock) {
		Objects.requireNonNull(stock, "stock must not be null");
		return new StockResponse(stock.id().value(), stock.productName().value(), stock.quantity().value(),
				stock.createdAt().value(), stock.updatedAt().value());
	}

}

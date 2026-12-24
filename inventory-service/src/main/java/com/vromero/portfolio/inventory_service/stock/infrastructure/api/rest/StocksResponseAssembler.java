package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest;

import java.util.List;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;

/** Builds the response of several stocks, each one built by {@link StockResponseAssembler}. */
public final class StocksResponseAssembler {

	private StocksResponseAssembler() {
	}

	/** The response of the stocks, in the same order. */
	public static StocksResponse toResponse(List<Stock> stocks) {
		Objects.requireNonNull(stocks, "stocks must not be null");
		return new StocksResponse(stocks.stream().map(StockResponseAssembler::toResponse).toList());
	}

}

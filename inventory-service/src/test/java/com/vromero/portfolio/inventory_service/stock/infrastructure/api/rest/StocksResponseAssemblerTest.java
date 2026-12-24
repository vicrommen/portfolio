package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest.StocksResponseAssertions.assertRepresents;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;

class StocksResponseAssemblerTest {

	@Test
	void representsEveryStockInTheSameOrder() {
		// Given two stocks
		List<Stock> stocks = List.of(StockMother.random(), StockMother.random());

		// When their response is built
		StocksResponse response = StocksResponseAssembler.toResponse(stocks);

		// Then it represents both, in the same order
		assertRepresents(stocks, response);
	}

}

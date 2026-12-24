package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest.StockResponseAssertions.assertRepresents;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;

class StockResponseAssemblerTest {

	@Test
	void representsEveryPartOfTheStock() {
		// Given a stock
		Stock stock = StockMother.random();

		// When its response is built
		StockResponse response = StockResponseAssembler.toResponse(stock);

		// Then it represents the stock
		assertRepresents(stock, response);
	}

}

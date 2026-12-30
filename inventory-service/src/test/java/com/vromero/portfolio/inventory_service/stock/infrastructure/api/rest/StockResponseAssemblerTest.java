package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest.StockResponseAssertions.assertRepresents;
import static org.assertj.core.api.Assertions.assertThat;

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

	@Test
	void showsOnlyTheAvailableUnits() {
		// Given a stock of 10 units, 3 of them reserved
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);

		// When its response is built
		StockResponse response = StockResponseAssembler.toResponse(stock);

		// Then its quantity is the 7 available
		assertThat(response.quantity()).isEqualTo(7);
	}

}

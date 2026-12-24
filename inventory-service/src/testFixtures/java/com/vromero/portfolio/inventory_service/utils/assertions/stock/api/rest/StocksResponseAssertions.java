package com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StocksResponse;

/**
 * Reusable assertions for {@link StocksResponse}.
 */
public final class StocksResponseAssertions {

	private StocksResponseAssertions() {
	}

	/** The response represents the stocks, in the same order. */
	public static void assertRepresents(List<Stock> expected, StocksResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.stocks()).hasSameSizeAs(expected);
		for (int index = 0; index < expected.size(); index++) {
			StockResponseAssertions.assertRepresents(expected.get(index), actual.stocks().get(index));
		}
	}

}

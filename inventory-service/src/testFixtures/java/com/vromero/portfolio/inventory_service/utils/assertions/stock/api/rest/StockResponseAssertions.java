package com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StockResponse;

/**
 * Reusable assertions for {@link StockResponse}.
 */
public final class StockResponseAssertions {

	private StockResponseAssertions() {
	}

	/** The response represents the stock: the value of every part. */
	public static void assertRepresents(Stock expected, StockResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.productId()).isEqualTo(expected.id().value());
		assertThat(actual.productName()).isEqualTo(expected.productName().value());
		assertThat(actual.quantity()).isEqualTo(expected.quantity().value());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt().value());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt().value());
	}

}

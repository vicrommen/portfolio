package com.vromero.portfolio.inventory_service.utils.mothers.adjustment.api.rest.adjust;

import java.util.Arrays;

import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust.AdjustStocksChangeRequest;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust.AdjustStocksRequest;

/**
 * Creates {@link AdjustStocksRequest} instances for tests.
 */
public final class AdjustStocksRequestMother {

	private AdjustStocksRequestMother() {
	}

	/** The adjustment of the stocks of two products. */
	public static AdjustStocksRequest random() {
		return of(AdjustStocksChangeRequestMother.random(), AdjustStocksChangeRequestMother.random());
	}

	/** The request with the given changes, which may be {@code null}, or with none. */
	public static AdjustStocksRequest of(AdjustStocksChangeRequest... changes) {
		return new AdjustStocksRequest(Arrays.asList(changes));
	}

	public static AdjustStocksRequest withoutAdjustments() {
		return new AdjustStocksRequest(null);
	}

}

package com.vromero.portfolio.inventory_service.utils.mothers.adjustment.api.rest.adjust;

import java.util.UUID;

import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust.AdjustStocksChangeRequest;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;

/**
 * Creates {@link AdjustStocksChangeRequest} instances for tests: valid changes, and copies of a change
 * with one value changed, for the scenarios that reject it.
 */
public final class AdjustStocksChangeRequestMother {

	private AdjustStocksChangeRequestMother() {
	}

	public static AdjustStocksChangeRequest random() {
		return from(ProductIdMother.random(), QuantityChangeMother.random());
	}

	/** The request of the given change of the stock of a product, as a client sends it. */
	public static AdjustStocksChangeRequest from(ProductId productId, QuantityChange change) {
		return new AdjustStocksChangeRequest(productId.value(), change.value());
	}

	public static AdjustStocksChangeRequest withProductId(AdjustStocksChangeRequest request, UUID productId) {
		return new AdjustStocksChangeRequest(productId, request.change());
	}

	public static AdjustStocksChangeRequest withChange(AdjustStocksChangeRequest request, Integer change) {
		return new AdjustStocksChangeRequest(request.productId(), change);
	}

}

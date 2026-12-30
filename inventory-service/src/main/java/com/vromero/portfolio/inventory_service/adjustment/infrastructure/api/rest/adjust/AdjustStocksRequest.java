package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;

/**
 * Body of the request that adjusts stocks: a list with the change of each product. Missing parts are kept
 * as {@code null}, for the use case to reject (ADR-0050).
 * <p>
 * The use case receives the changes by product, so its errors have no position in the list: they are
 * mapped to the members of the adjustments (ADR-0070).
 */
@DomainName(origin = "changes", target = "adjustments")
@DomainName(origin = "productId", target = "adjustments.productId")
@DomainName(origin = "change", target = "adjustments.change")
public record AdjustStocksRequest(List<AdjustStocksChangeRequest> adjustments) {

	/**
	 * The change of each product, as the use case receives them, or {@code null} if there is no list. An
	 * element that is {@code null} is converted as one with every part missing.
	 *
	 * @throws RepeatedProductException if two elements are of the same product, since only one of them could
	 * be kept
	 */
	Map<UUID, Integer> toChanges() {
		if (adjustments == null) {
			return null;
		}
		Map<UUID, Integer> changes = new LinkedHashMap<>();
		for (AdjustStocksChangeRequest element : adjustments) {
			AdjustStocksChangeRequest adjustment = element == null ? AdjustStocksChangeRequest.EMPTY : element;
			if (adjustment.productId() != null && changes.containsKey(adjustment.productId())) {
				throw new RepeatedProductException(adjustment.productId());
			}
			changes.put(adjustment.productId(), adjustment.change());
		}
		return changes;
	}

}

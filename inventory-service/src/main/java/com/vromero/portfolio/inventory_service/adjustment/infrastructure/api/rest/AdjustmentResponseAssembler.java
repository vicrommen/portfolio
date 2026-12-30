package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;

/**
 * Builds the response of an adjustment from the aggregate, so that every controller answers it in the same way.
 * The version is not converted: it is never in the body (ADR-0048).
 */
public final class AdjustmentResponseAssembler {

	private AdjustmentResponseAssembler() {
	}

	public static AdjustmentResponse toResponse(Adjustment adjustment) {
		Objects.requireNonNull(adjustment, "adjustment must not be null");
		return new AdjustmentResponse(adjustment.id().value(), adjustment.status().name(),
				toResponses(adjustment.changes()), adjustment.createdAt().value());
	}

	/** Sorted by the id of their product, so that the same adjustment is always answered in the same way. */
	private static List<AdjustmentChangeResponse> toResponses(StockChanges changes) {
		List<AdjustmentChangeResponse> responses = new ArrayList<>();
		changes.forEach((productId, change) -> responses
				.add(new AdjustmentChangeResponse(productId.value(), change.value())));
		responses.sort(Comparator.comparing(response -> response.productId().toString()));
		return responses;
	}

}

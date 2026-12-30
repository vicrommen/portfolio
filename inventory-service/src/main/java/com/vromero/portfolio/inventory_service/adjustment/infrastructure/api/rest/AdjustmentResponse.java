package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** An adjustment of the stocks of several products, as answered by the API. */
public record AdjustmentResponse(UUID id, String status, List<AdjustmentChangeResponse> changes,
		Instant createdAt) {
}

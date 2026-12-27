package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest;

import java.time.Instant;
import java.util.UUID;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * A product, as answered by the API.
 * <p>
 * The status is the name of the domain status (for example, {@code AVAILABLE}). The version is not in the
 * body: it travels in the {@code ETag} header (ADR-0048).
 */
public record ProductResponse(UUID id, String name, String description, MoneyResponse price, String status,
		Instant createdAt, Instant updatedAt) {
}

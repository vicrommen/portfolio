package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * A product that can be bought, as answered by the API to a buyer.
 * <p>
 * It has only what a buyer needs. The status is left out because it is always available, and the dates
 * because they only matter to whoever manages the catalog, who reads a {@link ProductResponse}.
 */
public record AvailableProductResponse(UUID id, String name, String description, MoneyResponse price) {
}

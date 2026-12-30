package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest;

import java.util.UUID;

/**
 * The change of the stock of a product, as part of an adjustment answered by the API: positive when units enter,
 * negative when they leave.
 */
public record AdjustmentChangeResponse(UUID productId, Integer change) {
}

package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import java.util.UUID;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * A line of an order, as answered by the API: the product, its name and unit price as they were when
 * the order was placed, the quantity and the total of the line (the unit price multiplied by the
 * quantity).
 */
public record OrderLineResponse(UUID productId, String productName, MoneyResponse unitPrice, int quantity,
		MoneyResponse total) {
}

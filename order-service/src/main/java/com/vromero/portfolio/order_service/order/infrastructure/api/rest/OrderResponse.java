package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyResponse;

/**
 * An order, as answered by the API.
 * <p>
 * The status is the name of the domain status (for example, {@code PENDING}). The reasons are
 * {@code null} until the cancellation is requested or the order is rejected. The version is not in
 * the body: it travels in the {@code ETag} header (ADR-0048).
 */
public record OrderResponse(UUID id, UUID customerId, String status, List<OrderLineResponse> lines,
		MoneyResponse total, AddressResponse shippingAddress, String cancellationReason, String rejectionReason,
		Instant createdAt, Instant updatedAt) {
}

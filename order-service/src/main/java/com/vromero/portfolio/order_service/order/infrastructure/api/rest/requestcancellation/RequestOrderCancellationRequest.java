package com.vromero.portfolio.order_service.order.infrastructure.api.rest.requestcancellation;

/**
 * Body of the request that requests the cancellation of an order. Nothing is validated here: a
 * missing reason is kept as {@code null}, for the domain to reject (ADR-0050).
 */
public record RequestOrderCancellationRequest(String cancellationReason) {
}

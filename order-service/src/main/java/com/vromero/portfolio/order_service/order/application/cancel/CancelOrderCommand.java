package com.vromero.portfolio.order_service.order.application.cancel;

import java.util.UUID;

/**
 * What another service asks for to cancel an order, once what was done for it has been undone.
 *
 * @param orderId the id of the order whose cancellation was requested
 */
public record CancelOrderCommand(UUID orderId) {
}

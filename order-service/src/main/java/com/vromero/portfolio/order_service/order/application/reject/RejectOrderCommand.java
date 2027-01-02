package com.vromero.portfolio.order_service.order.application.reject;

import java.util.UUID;

/**
 * What another service asks for to reject an order, once a step that processes it has not accepted it.
 *
 * @param orderId the id of the pending order
 * @param rejectionReason why it is rejected
 */
public record RejectOrderCommand(UUID orderId, String rejectionReason) {
}

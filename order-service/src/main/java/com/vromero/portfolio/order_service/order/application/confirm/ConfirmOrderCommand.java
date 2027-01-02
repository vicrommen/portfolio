package com.vromero.portfolio.order_service.order.application.confirm;

import java.util.UUID;

/**
 * What another service asks for to confirm an order, once every step that processes it has accepted it.
 *
 * @param orderId the id of the pending order
 */
public record ConfirmOrderCommand(UUID orderId) {
}

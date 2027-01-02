package com.vromero.portfolio.order_service.order.infrastructure.messaging.kafka.command.cancelorder.v1;

import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.cancel.CancelOrderCommand;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandPayload;

/**
 * Payload of a {@code cancel-order.v1} command: the order to cancel. If it is missing, it is kept as
 * {@code null}, for the domain to reject it.
 */
record CancelOrderPayload(UUID orderId) implements CommandPayload<CancelOrderCommand> {

	@Override
	public CancelOrderCommand toCommand() {
		return new CancelOrderCommand(orderId);
	}

}

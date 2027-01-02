package com.vromero.portfolio.order_service.order.infrastructure.messaging.kafka.command.confirmorder.v1;

import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.confirm.ConfirmOrderCommand;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandPayload;

/**
 * Payload of a {@code confirm-order.v1} command: the order to confirm. If it is missing, it is kept as
 * {@code null}, for the domain to reject it.
 */
record ConfirmOrderPayload(UUID orderId) implements CommandPayload<ConfirmOrderCommand> {

	@Override
	public ConfirmOrderCommand toCommand() {
		return new ConfirmOrderCommand(orderId);
	}

}

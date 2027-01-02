package com.vromero.portfolio.order_service.order.infrastructure.messaging.kafka.command.rejectorder.v1;

import java.util.UUID;

import com.vromero.portfolio.order_service.order.application.reject.RejectOrderCommand;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandPayload;

/**
 * Payload of a {@code reject-order.v1} command: the order to reject and the reason. If any of them is missing, it is
 * kept as {@code null}, for the domain to reject it.
 */
record RejectOrderPayload(UUID orderId, String rejectionReason) implements CommandPayload<RejectOrderCommand> {

	@Override
	public RejectOrderCommand toCommand() {
		return new RejectOrderCommand(orderId, rejectionReason);
	}

}

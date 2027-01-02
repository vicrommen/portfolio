package com.vromero.portfolio.order_service.order.infrastructure.messaging.kafka.command.rejectorder.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.application.reject.RejectOrderCommand;
import com.vromero.portfolio.order_service.order.application.reject.RejectOrderProcessor;
import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandBinding;

/**
 * Receives the {@code reject-order.v1} commands.
 */
@Component
class RejectOrderBinding implements CommandBinding<RejectOrderPayload, RejectOrderCommand> {

	private final RejectOrderProcessor rejectOrderProcessor;

	RejectOrderBinding(RejectOrderProcessor rejectOrderProcessor) {
		this.rejectOrderProcessor = rejectOrderProcessor;
	}

	@Override
	public String commandType() {
		return "reject-order.v1";
	}

	@Override
	public Class<RejectOrderPayload> payloadType() {
		return RejectOrderPayload.class;
	}

	@Override
	public CommandProcessor<RejectOrderCommand> processor() {
		return rejectOrderProcessor;
	}

}

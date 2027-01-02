package com.vromero.portfolio.order_service.order.infrastructure.messaging.kafka.command.confirmorder.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.application.confirm.ConfirmOrderCommand;
import com.vromero.portfolio.order_service.order.application.confirm.ConfirmOrderProcessor;
import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandBinding;

/**
 * Receives the {@code confirm-order.v1} commands.
 */
@Component
class ConfirmOrderBinding implements CommandBinding<ConfirmOrderPayload, ConfirmOrderCommand> {

	private final ConfirmOrderProcessor confirmOrderProcessor;

	ConfirmOrderBinding(ConfirmOrderProcessor confirmOrderProcessor) {
		this.confirmOrderProcessor = confirmOrderProcessor;
	}

	@Override
	public String commandType() {
		return "confirm-order.v1";
	}

	@Override
	public Class<ConfirmOrderPayload> payloadType() {
		return ConfirmOrderPayload.class;
	}

	@Override
	public CommandProcessor<ConfirmOrderCommand> processor() {
		return confirmOrderProcessor;
	}

}

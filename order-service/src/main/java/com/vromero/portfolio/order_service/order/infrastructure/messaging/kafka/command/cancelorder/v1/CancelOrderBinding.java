package com.vromero.portfolio.order_service.order.infrastructure.messaging.kafka.command.cancelorder.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.application.cancel.CancelOrderCommand;
import com.vromero.portfolio.order_service.order.application.cancel.CancelOrderProcessor;
import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandBinding;

/**
 * Receives the {@code cancel-order.v1} commands.
 */
@Component
class CancelOrderBinding implements CommandBinding<CancelOrderPayload, CancelOrderCommand> {

	private final CancelOrderProcessor cancelOrderProcessor;

	CancelOrderBinding(CancelOrderProcessor cancelOrderProcessor) {
		this.cancelOrderProcessor = cancelOrderProcessor;
	}

	@Override
	public String commandType() {
		return "cancel-order.v1";
	}

	@Override
	public Class<CancelOrderPayload> payloadType() {
		return CancelOrderPayload.class;
	}

	@Override
	public CommandProcessor<CancelOrderCommand> processor() {
		return cancelOrderProcessor;
	}

}

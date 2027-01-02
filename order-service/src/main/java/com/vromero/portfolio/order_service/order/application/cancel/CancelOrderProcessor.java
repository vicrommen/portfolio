package com.vromero.portfolio.order_service.order.application.cancel;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;

/**
 * Cancels the order that a command asks for.
 */
@Component
public class CancelOrderProcessor implements CommandProcessor<CancelOrderCommand> {

	private final CancelOrder cancelOrder;

	public CancelOrderProcessor(CancelOrder cancelOrder) {
		this.cancelOrder = cancelOrder;
	}

	@Override
	public void process(CancelOrderCommand command) {
		cancelOrder.cancel(command.orderId());
	}

}

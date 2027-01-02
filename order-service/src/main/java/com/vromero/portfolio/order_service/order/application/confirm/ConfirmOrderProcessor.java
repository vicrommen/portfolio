package com.vromero.portfolio.order_service.order.application.confirm;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;

/**
 * Confirms the order that a command asks for.
 */
@Component
public class ConfirmOrderProcessor implements CommandProcessor<ConfirmOrderCommand> {

	private final ConfirmOrder confirmOrder;

	public ConfirmOrderProcessor(ConfirmOrder confirmOrder) {
		this.confirmOrder = confirmOrder;
	}

	@Override
	public void process(ConfirmOrderCommand command) {
		confirmOrder.confirm(command.orderId());
	}

}

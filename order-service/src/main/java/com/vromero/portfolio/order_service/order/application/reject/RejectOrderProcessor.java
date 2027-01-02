package com.vromero.portfolio.order_service.order.application.reject;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;

/**
 * Rejects the order that a command asks for.
 */
@Component
public class RejectOrderProcessor implements CommandProcessor<RejectOrderCommand> {

	private final RejectOrder rejectOrder;

	public RejectOrderProcessor(RejectOrder rejectOrder) {
		this.rejectOrder = rejectOrder;
	}

	@Override
	public void process(RejectOrderCommand command) {
		rejectOrder.reject(command.orderId(), command.rejectionReason());
	}

}

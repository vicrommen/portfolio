package com.vromero.portfolio.inventory_service.adjustment.application.confirm;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;

/**
 * Confirms the reservation of stock that a command asks for.
 */
@Component
public class ConfirmStockReservationProcessor implements CommandProcessor<ConfirmStockReservationCommand> {

	private final ConfirmStockReservation confirmStockReservation;

	public ConfirmStockReservationProcessor(ConfirmStockReservation confirmStockReservation) {
		this.confirmStockReservation = confirmStockReservation;
	}

	@Override
	public void process(ConfirmStockReservationCommand command) {
		confirmStockReservation.confirm(command.adjustmentId());
	}

}

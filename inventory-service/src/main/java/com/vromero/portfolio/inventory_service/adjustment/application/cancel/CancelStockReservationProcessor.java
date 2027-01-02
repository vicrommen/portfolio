package com.vromero.portfolio.inventory_service.adjustment.application.cancel;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;

/**
 * Cancels the reservation of stock that a command asks for.
 */
@Component
public class CancelStockReservationProcessor implements CommandProcessor<CancelStockReservationCommand> {

	private final CancelStockReservation cancelStockReservation;

	public CancelStockReservationProcessor(CancelStockReservation cancelStockReservation) {
		this.cancelStockReservation = cancelStockReservation;
	}

	@Override
	public void process(CancelStockReservationCommand command) {
		cancelStockReservation.cancel(command.adjustmentId());
	}

}

package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.confirmstockreservation.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.adjustment.application.confirm.ConfirmStockReservationCommand;
import com.vromero.portfolio.inventory_service.adjustment.application.confirm.ConfirmStockReservationProcessor;
import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandBinding;

/**
 * Receives the {@code confirm-stock-reservation.v1} commands.
 */
@Component
class ConfirmStockReservationBinding
		implements CommandBinding<ConfirmStockReservationPayload, ConfirmStockReservationCommand> {

	private final ConfirmStockReservationProcessor confirmStockReservationProcessor;

	ConfirmStockReservationBinding(ConfirmStockReservationProcessor confirmStockReservationProcessor) {
		this.confirmStockReservationProcessor = confirmStockReservationProcessor;
	}

	@Override
	public String commandType() {
		return "confirm-stock-reservation.v1";
	}

	@Override
	public Class<ConfirmStockReservationPayload> payloadType() {
		return ConfirmStockReservationPayload.class;
	}

	@Override
	public CommandProcessor<ConfirmStockReservationCommand> processor() {
		return confirmStockReservationProcessor;
	}

}

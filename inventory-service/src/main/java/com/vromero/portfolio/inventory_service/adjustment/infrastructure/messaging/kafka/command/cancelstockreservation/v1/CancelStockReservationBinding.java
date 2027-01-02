package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.cancelstockreservation.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.adjustment.application.cancel.CancelStockReservationCommand;
import com.vromero.portfolio.inventory_service.adjustment.application.cancel.CancelStockReservationProcessor;
import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandBinding;

/**
 * Receives the {@code cancel-stock-reservation.v1} commands.
 */
@Component
class CancelStockReservationBinding
		implements CommandBinding<CancelStockReservationPayload, CancelStockReservationCommand> {

	private final CancelStockReservationProcessor cancelStockReservationProcessor;

	CancelStockReservationBinding(CancelStockReservationProcessor cancelStockReservationProcessor) {
		this.cancelStockReservationProcessor = cancelStockReservationProcessor;
	}

	@Override
	public String commandType() {
		return "cancel-stock-reservation.v1";
	}

	@Override
	public Class<CancelStockReservationPayload> payloadType() {
		return CancelStockReservationPayload.class;
	}

	@Override
	public CommandProcessor<CancelStockReservationCommand> processor() {
		return cancelStockReservationProcessor;
	}

}

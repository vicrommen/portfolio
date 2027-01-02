package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.cancelstockreservation.v1;

import java.util.UUID;

import com.vromero.portfolio.inventory_service.adjustment.application.cancel.CancelStockReservationCommand;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandPayload;

/**
 * Payload of a {@code cancel-stock-reservation.v1} command: the adjustment to cancel. If it is missing, it is kept
 * as {@code null}, for the domain to reject it.
 */
record CancelStockReservationPayload(UUID adjustmentId) implements CommandPayload<CancelStockReservationCommand> {

	@Override
	public CancelStockReservationCommand toCommand() {
		return new CancelStockReservationCommand(adjustmentId);
	}

}

package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.confirmstockreservation.v1;

import java.util.UUID;

import com.vromero.portfolio.inventory_service.adjustment.application.confirm.ConfirmStockReservationCommand;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandPayload;

/**
 * Payload of a {@code confirm-stock-reservation.v1} command: the adjustment to confirm. If it is missing, it is
 * kept as {@code null}, for the domain to reject it.
 */
record ConfirmStockReservationPayload(UUID adjustmentId) implements CommandPayload<ConfirmStockReservationCommand> {

	@Override
	public ConfirmStockReservationCommand toCommand() {
		return new ConfirmStockReservationCommand(adjustmentId);
	}

}

package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.reservestock.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.adjustment.application.reserve.ReserveStockCommand;
import com.vromero.portfolio.inventory_service.adjustment.application.reserve.ReserveStockProcessor;
import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandBinding;

/**
 * Receives the {@code reserve-stock.v1} commands.
 */
@Component
class ReserveStockBinding implements CommandBinding<ReserveStockPayload, ReserveStockCommand> {

	private final ReserveStockProcessor reserveStockProcessor;

	ReserveStockBinding(ReserveStockProcessor reserveStockProcessor) {
		this.reserveStockProcessor = reserveStockProcessor;
	}

	@Override
	public String commandType() {
		return "reserve-stock.v1";
	}

	@Override
	public Class<ReserveStockPayload> payloadType() {
		return ReserveStockPayload.class;
	}

	@Override
	public CommandProcessor<ReserveStockCommand> processor() {
		return reserveStockProcessor;
	}

}

package com.vromero.portfolio.inventory_service.adjustment.application.reserve;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.shared_kernel.application.command.CommandProcessor;

/**
 * Reserves the stock that a command asks for.
 */
@Component
public class ReserveStockProcessor implements CommandProcessor<ReserveStockCommand> {

	private final ReserveStock reserveStock;

	public ReserveStockProcessor(ReserveStock reserveStock) {
		this.reserveStock = reserveStock;
	}

	@Override
	public void process(ReserveStockCommand command) {
		reserveStock.reserve(command.adjustmentId(), command.unitsByProduct());
	}

}

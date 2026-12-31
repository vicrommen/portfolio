package com.vromero.portfolio.inventory_service.adjustment.infrastructure.messaging.kafka.command.reservestock.v1;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.vromero.portfolio.inventory_service.adjustment.application.reserve.ReserveStockCommand;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.CommandPayload;
import com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command.UnprocessableCommandException;

/**
 * Payload of a {@code reserve-stock.v1} command: the adjustment to create and the units to reserve of each
 * product. Missing parts are kept as {@code null}, for the domain to reject.
 */
record ReserveStockPayload(UUID adjustmentId, List<ProductUnits> products)
		implements CommandPayload<ReserveStockCommand> {

	record ProductUnits(UUID productId, Integer units) {
	}

	/**
	 * @throws UnprocessableCommandException if a product is repeated, since only one of its units could be kept
	 */
	@Override
	public ReserveStockCommand toCommand() {
		return new ReserveStockCommand(adjustmentId, products == null ? null : unitsByProduct());
	}

	private Map<UUID, Integer> unitsByProduct() {
		Map<UUID, Integer> unitsByProduct = new LinkedHashMap<>();
		for (ProductUnits product : products) {
			if (unitsByProduct.containsKey(product.productId())) {
				throw new UnprocessableCommandException("products must not repeat a product, but repeated "
						+ product.productId());
			}
			unitsByProduct.put(product.productId(), product.units());
		}
		return unitsByProduct;
	}

}

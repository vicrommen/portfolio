package com.vromero.portfolio.inventory_service.adjustment.application.reserve;

import java.util.Map;
import java.util.UUID;

/**
 * What another service asks for to reserve stock.
 *
 * @param adjustmentId the id of the new adjustment, chosen by the issuer to confirm or cancel it later
 * @param unitsByProduct the units to reserve of each product, as positive numbers, by the id of the product
 */
public record ReserveStockCommand(UUID adjustmentId, Map<UUID, Integer> unitsByProduct) {
}

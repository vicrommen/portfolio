package com.vromero.portfolio.inventory_service.adjustment.application.confirm;

import java.util.UUID;

/**
 * What another service asks for to confirm a reservation of stock, so that its units leave the stocks.
 *
 * @param adjustmentId the id of the pending adjustment, the one that the issuer chose to reserve the stock
 */
public record ConfirmStockReservationCommand(UUID adjustmentId) {
}

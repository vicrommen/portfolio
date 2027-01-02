package com.vromero.portfolio.inventory_service.adjustment.application.cancel;

import java.util.UUID;

/**
 * What another service asks for to cancel a reservation of stock, so that its units are available again.
 *
 * @param adjustmentId the id of the adjustment, pending or confirmed, the one that the issuer chose to reserve the stock
 */
public record CancelStockReservationCommand(UUID adjustmentId) {
}

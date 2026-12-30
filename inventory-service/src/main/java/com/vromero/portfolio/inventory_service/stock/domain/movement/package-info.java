/**
 * Movements of a stock: the units that enter or leave it.
 * <p>
 * Contains the movement, its identifier, its status, its repositories, since it is stored apart from the stock, and
 * the exceptions raised when it is applied to the stock of another product or in a
 * status that does not allow it, when its units enter and only an exit is allowed, or when its id was already
 * used for another operation.
 */
package com.vromero.portfolio.inventory_service.stock.domain.movement;

package com.vromero.portfolio.order_service.order.application.place;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.Price;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.ProductName;
import com.vromero.portfolio.order_service.order.domain.line.Quantity;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * A line of the order to place, as scalars: the product, its unit price and currency, and the
 * quantity. It is not validated here: the domain validates every part when the order is placed.
 */
public record Line(UUID productId, String productName, BigDecimal unitPrice, Currency currency, Integer quantity) {

	/**
	 * The lines as value objects. Missing lines are kept as {@code null}, for the domain to reject, and
	 * a part rejected in a line is named after its position (for example, {@code lines[1].quantity}).
	 */
	static OrderLines toOrderLines(List<Line> lines) {
		return OrderLines.of(Lists.convert(OrderLines.NAME, lines, Line::toOrderLine));
	}

	OrderLine toOrderLine() {
		return OrderLine.of(ProductId.of(productId), ProductName.of(productName), Price.of(unitPrice, currency),
				Quantity.of(quantity));
	}

}

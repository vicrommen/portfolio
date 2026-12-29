package com.vromero.portfolio.order_service.order.application.place;

import java.util.List;
import java.util.UUID;

import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.Quantity;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLine;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLines;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * A line of the order to place, as scalars: the product and the quantity. Its name and its price are not
 * received: they come from the {@link ProductCatalog}. It is not validated here: the domain validates every
 * part when the order is placed.
 */
public record Line(UUID productId, Integer quantity) {

	/**
	 * The lines as value objects. Missing lines are kept as {@code null}, for the domain to reject, and
	 * a part rejected in a line is named after its position (for example, {@code lines[1].quantity}).
	 */
	static RequestedLines toRequestedLines(List<Line> lines) {
		return RequestedLines.of(Lists.convert(OrderLines.NAME, lines, Line::toRequestedLine));
	}

	RequestedLine toRequestedLine() {
		return RequestedLine.of(ProductId.of(productId), Quantity.of(quantity));
	}

}

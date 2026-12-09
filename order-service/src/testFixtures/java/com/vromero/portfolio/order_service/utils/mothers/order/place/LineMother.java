package com.vromero.portfolio.order_service.utils.mothers.order.place;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;

public final class LineMother {

	private LineMother() {
	}

	public static Line random() {
		return from(OrderLineMother.random());
	}

	/** The scalars of the given line, as a caller of the use case sends them. */
	public static Line from(OrderLine line) {
		return new Line(line.productId().value(), line.productName().value(), line.unitPrice().amount(),
				line.unitPrice().currency(), line.quantity().value());
	}

	/** A line without quantity, as sent by a caller that left it out. */
	public static Line withoutQuantity() {
		Line line = random();
		return new Line(line.productId(), line.productName(), line.unitPrice(), line.currency(), null);
	}

}

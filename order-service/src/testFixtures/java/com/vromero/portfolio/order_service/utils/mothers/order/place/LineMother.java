package com.vromero.portfolio.order_service.utils.mothers.order.place;

import com.vromero.portfolio.order_service.order.application.place.Line;
import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLine;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;

public final class LineMother {

	private LineMother() {
	}

	public static Line random() {
		return from(OrderLineMother.random());
	}

	/** The scalars of the given line, as a caller of the use case sends them. */
	public static Line from(OrderLine line) {
		return new Line(line.productId().value(), line.quantity().value());
	}

	/** The scalars of the given requested line. */
	public static Line from(RequestedLine line) {
		return new Line(line.productId().value(), line.quantity().value());
	}

	/** A line without quantity, as sent by a caller that left it out. */
	public static Line withoutQuantity() {
		return new Line(random().productId(), null);
	}

}

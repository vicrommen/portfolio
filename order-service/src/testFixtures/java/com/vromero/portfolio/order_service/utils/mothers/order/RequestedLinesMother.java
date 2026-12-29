package com.vromero.portfolio.order_service.utils.mothers.order;

import java.util.List;
import java.util.stream.Stream;

import com.vromero.portfolio.order_service.order.domain.line.RequestedLine;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLines;

/**
 * Creates {@link RequestedLines} instances, and their values, for tests.
 */
public final class RequestedLinesMother {

	private RequestedLinesMother() {
	}

	/** Two lines of different products. */
	public static RequestedLines random() {
		return RequestedLines.of(valueOfProducts(2));
	}

	public static RequestedLines of(RequestedLine... lines) {
		return RequestedLines.of(List.of(lines));
	}

	/** The value of lines of the given number of different products, valid or not. */
	public static List<RequestedLine> valueOfProducts(int count) {
		return Stream.generate(RequestedLineMother::random).limit(count).toList();
	}

}

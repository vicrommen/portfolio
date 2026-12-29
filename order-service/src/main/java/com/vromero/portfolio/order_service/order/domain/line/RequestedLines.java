package com.vromero.portfolio.order_service.order.domain.line;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * The lines that a customer asks for when placing an order.
 * <p>
 * Invariants: at least one line, none of them null, and at most {@value #MAX_PRODUCTS} different products.
 * Lines that repeat a product count as one, since {@link OrderLines} merges them. The list is copied, so
 * it cannot be modified from outside.
 */
@ValueObjectName(OrderLines.NAME)
public final class RequestedLines extends Value<List<RequestedLine>> {

	/** The most different products that an order can have when it is placed. */
	public static final int MAX_PRODUCTS = 100;

	private RequestedLines(List<RequestedLine> value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static RequestedLines of(List<RequestedLine> value) {
		return ValueUtils.ofNullable(value, RequestedLines::new);
	}

	/** The different products of the lines, in the order in which they first appear. */
	public Set<ProductId> productIds() {
		return value().stream().map(RequestedLine::productId).collect(Collectors.toCollection(LinkedHashSet::new));
	}

	@Override
	protected List<RequestedLine> normalize(List<RequestedLine> value) {
		// Null lines are kept, so that validate() rejects them naming their position.
		return value == null ? null : Collections.unmodifiableList(new ArrayList<>(value));
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Lists.requireNotEmpty(this);
		Lists.requireNoNullElements(this);
		int products = productIds().size();
		if (products > MAX_PRODUCTS) {
			throw new TooManyProductsException(MAX_PRODUCTS, products);
		}
	}

}

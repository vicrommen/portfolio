package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * What a customer asks for in a line of an order: a quantity of a product. The name and the price of the
 * product are not part of it, since the customer does not decide them: they complete it into an
 * {@link OrderLine}.
 * <p>
 * Composite value object. Invariant: both parts are mandatory. Immutable; two are equal if their product
 * and quantity are equal.
 */
public final class RequestedLine {

	private static final String PRODUCT_ID = "productId";
	private static final String QUANTITY = "quantity";

	private final ProductId productId;
	private final Quantity quantity;

	private RequestedLine(ProductId productId, Quantity quantity) {
		this.productId = requireNonNull(ValueUtils.of(PRODUCT_ID, productId));
		this.quantity = requireNonNull(ValueUtils.of(QUANTITY, quantity));
	}

	public static RequestedLine of(ProductId productId, Quantity quantity) {
		return new RequestedLine(productId, quantity);
	}

	public ProductId productId() {
		return productId;
	}

	public Quantity quantity() {
		return quantity;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof RequestedLine line)) {
			return false;
		}
		return productId.equals(line.productId) && quantity.equals(line.quantity);
	}

	@Override
	public int hashCode() {
		return Objects.hash(productId, quantity);
	}

	@Override
	public String toString() {
		return "RequestedLine[productId=" + productId + ", quantity=" + quantity + "]";
	}

}

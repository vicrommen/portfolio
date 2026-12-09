package com.vromero.portfolio.order_service.order.domain.line;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * Line of an order: a quantity of a product at a unit price. Composite value object: every part is a
 * value object that protects its own invariants.
 * <p>
 * Invariants:
 * <ul>
 * <li>The product, its name, the unit price and the quantity are mandatory. The name and the price
 * are a copy of the product as it was when the order was placed, so later changes in the catalog do
 * not affect the order.</li>
 * <li>The total is always the unit price multiplied by the quantity: it is calculated on
 * construction and never received.</li>
 * </ul>
 * Immutable; two lines are equal if their product, name, unit price and quantity are equal.
 */
public final class OrderLine {

	private static final String PRODUCT_ID = "productId";
	private static final String PRODUCT_NAME = "productName";
	private static final String UNIT_PRICE = "unitPrice";
	private static final String QUANTITY = "quantity";
	private static final String LINE = "line";

	private final ProductId productId;
	private final ProductName productName;
	private final Price unitPrice;
	private final Quantity quantity;
	private final Total total;

	private OrderLine(ProductId productId, ProductName productName, Price unitPrice, Quantity quantity) {
		this.productId = requireNonNull(ValueUtils.of(PRODUCT_ID, productId));
		this.productName = requireNonNull(ValueUtils.of(PRODUCT_NAME, productName));
		this.unitPrice = requireNonNull(ValueUtils.of(UNIT_PRICE, unitPrice));
		this.quantity = requireNonNull(ValueUtils.of(QUANTITY, quantity));
		this.total = Total.of(unitPrice, quantity);
	}

	public static OrderLine of(ProductId productId, ProductName productName, Price unitPrice, Quantity quantity) {
		return new OrderLine(productId, productName, unitPrice, quantity);
	}

	/**
	 * Merges another line of the same product into this one: the result has the sum of both
	 * quantities. Lines that repeat a product are merged instead of rejected.
	 *
	 * @throws ConflictingOrderLinesException if the other line has a different product name or unit
	 * price, since adding the quantities would hide the difference
	 * @throws IllegalArgumentException if the other line is of another product, which is a
	 * programming error
	 */
	public OrderLine mergeWith(OrderLine other) {
		requireNonNull(ValueUtils.of(LINE, other));
		if (!productId.equals(other.productId)) {
			throw new IllegalArgumentException("Only lines of the same product can be merged: " + productId
					+ " and " + other.productId);
		}
		if (!productName.equals(other.productName) || !unitPrice.equals(other.unitPrice)) {
			throw new ConflictingOrderLinesException(this, other);
		}
		return new OrderLine(productId, productName, unitPrice, quantity.add(other.quantity));
	}

	public ProductId productId() {
		return productId;
	}

	public ProductName productName() {
		return productName;
	}

	public Price unitPrice() {
		return unitPrice;
	}

	public Quantity quantity() {
		return quantity;
	}

	public Total total() {
		return total;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof OrderLine line)) {
			return false;
		}
		return productId.equals(line.productId) && productName.equals(line.productName)
				&& unitPrice.equals(line.unitPrice) && quantity.equals(line.quantity);
	}

	@Override
	public int hashCode() {
		return Objects.hash(productId, productName, unitPrice, quantity);
	}

	@Override
	public String toString() {
		return "OrderLine[productId=" + productId + ", productName=" + productName + ", unitPrice=" + unitPrice
				+ ", quantity=" + quantity + ", total=" + total + "]";
	}

}

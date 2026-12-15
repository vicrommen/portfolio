package com.vromero.portfolio.order_service.order.domain.line;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * Lines of an order.
 * <p>
 * Invariants: at least one line, none of them null, and all of them in the same currency. Lines
 * that repeat a product are merged into one, at the position where the product first appears, with
 * the sum of their quantities (see {@link OrderLine#mergeWith(OrderLine)}). The list is copied, so it
 * cannot be modified from outside.
 * <p>
 * The total is calculated when it is requested, not stored.
 */
@ValueObjectName(OrderLines.NAME)
public final class OrderLines extends Value<List<OrderLine>> {

	/** Public name of the lines, also used to name the position of a line rejected while building it. */
	public static final String NAME = "lines";

	private OrderLines(List<OrderLine> value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static OrderLines of(List<OrderLine> value) {
		return ValueUtils.ofNullable(value, OrderLines::new);
	}

	/**
	 * The sum of the totals of every line.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.CurrencyMismatchException never, since the
	 * currency of the lines is validated on construction
	 */
	public Total total() {
		return value().stream().map(OrderLine::total).reduce(Total::add).orElseThrow();
	}

	/**
	 * Merges the lines that repeat a product. A list with null lines is copied as it is, so that
	 * {@link #validate()} rejects it naming the null line.
	 */
	@Override
	protected List<OrderLine> normalize(List<OrderLine> value) {
		if (value == null) {
			return null;
		}
		if (value.stream().anyMatch(Objects::isNull)) {
			return Collections.unmodifiableList(new ArrayList<>(value));
		}
		Map<ProductId, OrderLine> byProduct = new LinkedHashMap<>();
		value.forEach(line -> byProduct.merge(line.productId(), line, OrderLine::mergeWith));
		return List.copyOf(byProduct.values());
	}

	@Override
	protected void validate() {
		Validations.requireNonNull(this);
		Lists.requireNotEmpty(this);
		Lists.requireNoNullElements(this);
		requireSameCurrency();
	}

	/**
	 * Rejects lines in different currencies. Adding their totals already checks it ({@link Total#add}
	 * throws a {@code CurrencyMismatchException}), so the total is calculated only to validate it and
	 * then discarded: the rule stays in a single place.
	 */
	private void requireSameCurrency() {
		total();
	}

}

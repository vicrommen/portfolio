package com.vromero.portfolio.order_service.order.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.math.BigDecimal;
import java.util.Currency;

import com.vromero.portfolio.shared_kernel.domain.Money;
import com.vromero.portfolio.shared_kernel.domain.Numbers;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * Total amount of an order line.
 * <p>
 * Invariant: it is always the unit price multiplied by the quantity, in the currency of the price.
 * It can only be calculated from them, never created from an amount, so a total that does not match
 * its price and quantity cannot exist. As a consequence, it is never negative.
 */
@ValueObjectName("total")
public final class Total extends Money {

	private static final String UNIT_PRICE = "unitPrice";
	private static final String QUANTITY = "quantity";

	private Total(BigDecimal amount, Currency currency) {
		super(amount, currency);
	}

	public static Total of(Price unitPrice, Quantity quantity) {
		requireNonNull(ValueUtils.of(UNIT_PRICE, unitPrice));
		requireNonNull(ValueUtils.of(QUANTITY, quantity));
		BigDecimal amount = unitPrice.amount().multiply(BigDecimal.valueOf(quantity.value()));
		return new Total(amount, unitPrice.currency());
	}

	@Override
	protected void validate() {
		Numbers.requireNotNegative(this);
	}

}

package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.math.BigDecimal;
import java.util.Currency;

/**
 * An amount in a currency, as received by a REST API, with the same shape as {@link MoneyResponse}:
 * {@code {"amount": "12.50", "currency": "EUR"}}.
 * <p>
 * Clients send the amount as a string, like the responses, although a JSON number is accepted too.
 * The currency is its ISO 4217 code: an unknown code is rejected when the JSON is read. Nothing else
 * is validated here: missing parts are kept as {@code null}, for the domain to reject (ADR-0043).
 */
public record MoneyRequest(BigDecimal amount, Currency currency) {
}

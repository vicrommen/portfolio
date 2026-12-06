package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

/**
 * Persistence form of an amount inside a JSON column. The amount is a string ({@code "19.99"}), not
 * a JSON number, so JSON parsers do not read it as a floating point number and lose precision. The
 * currency is its ISO 4217 code ({@code "EUR"}).
 */
public record MoneyJson(String amount, String currency) {
}

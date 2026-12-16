package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.util.Objects;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Raised when a filter of a search is rejected: by its own rules (the number of its values) or by
 * the white list of the searched aggregate (its field, its operator or one of its values,
 * ADR-0062). It wraps the rejection as its cause and tells which filter was rejected, by its field
 * and operator, so that an adapter can name the filter as its caller wrote it (for example, the
 * query parameter {@code createdAt[lt]}).
 * <p>
 * It keeps the code, the name and the reason of its cause, so callers see the same error as
 * without it. It has no code of its own.
 */
public class InvalidFilterException extends InvalidValueException {

	private final String filterField;
	private final FilterOperator operator;

	/**
	 * @param filterField the field of the rejected filter, as the filter holds it (for example,
	 * {@code createdAt})
	 * @param operator the operator of the rejected filter
	 * @param cause the rejection of a part of the filter
	 */
	public InvalidFilterException(String filterField, FilterOperator operator, InvalidValueException cause) {
		super(Objects.requireNonNull(cause, "cause must not be null").code(), cause.field(), cause.reason());
		this.filterField = Objects.requireNonNull(filterField, "filterField must not be null");
		this.operator = Objects.requireNonNull(operator, "operator must not be null");
		initCause(cause);
	}

	/** The field of the rejected filter (for example, {@code createdAt}). */
	public String filterField() {
		return filterField;
	}

	/** The operator of the rejected filter. */
	public FilterOperator operator() {
		return operator;
	}

	/**
	 * The message of the cause, preceded by the filter it was rejected in:
	 * {@code "Filter createdAt LT: createdAt must be an ISO-8601 instant, ..."}.
	 */
	@Override
	public String getMessage() {
		return "Filter " + filterField + " " + operator + ": " + super.getMessage();
	}

}

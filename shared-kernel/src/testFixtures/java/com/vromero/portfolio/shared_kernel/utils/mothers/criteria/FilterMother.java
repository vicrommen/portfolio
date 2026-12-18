package com.vromero.portfolio.shared_kernel.utils.mothers.criteria;

import java.util.List;
import java.util.stream.IntStream;

import com.vromero.portfolio.shared_kernel.domain.criteria.Filter;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;

/**
 * Creates filters and their raw parts for tests. Their fields match the white list of
 * {@link SearchableFieldsMother}: {@code status} (text), {@code createdAt} (instants) and
 * {@code name} (text compared ignoring case).
 */
public final class FilterMother {

	private static final String FROM = "2026-01-01T00:00:00Z";
	private static final String TO = "2026-02-01T00:00:00Z";

	private FilterMother() {
	}

	/** A filter on a field equal to a single value. */
	public static Filter equalTo() {
		return Filter.of(field(), FilterOperator.EQ, value());
	}

	/** A filter on a field between two values. */
	public static Filter between() {
		return Filter.of("createdAt", FilterOperator.BETWEEN, List.of(from(), to()));
	}

	/** The status compared with a single value, with the given operator. */
	public static Filter onStatus(FilterOperator operator) {
		return Filter.of(field(), operator, value());
	}

	/** The status compared with two values, with the given operator. */
	public static Filter onTwoStatuses(FilterOperator operator) {
		return Filter.of(field(), operator, twoValues());
	}

	/** The creation instant compared with {@link #from()}, with the given operator. */
	public static Filter onCreationInstant(FilterOperator operator) {
		return Filter.of("createdAt", operator, from());
	}

	/** The name, which ignores case, equal to a text with upper case letters. */
	public static Filter nameEqualTo() {
		return Filter.of("name", FilterOperator.EQ, mixedCaseText());
	}

	/** The name containing a text with the wildcards of {@code like} and its escape character. */
	public static Filter nameContainingWildcards() {
		return Filter.of("name", FilterOperator.CONTAINS, textWithWildcards());
	}

	/** The creation instant containing a text, for white lists that wrongly allow it. */
	public static Filter creationInstantContaining() {
		return Filter.of("createdAt", FilterOperator.CONTAINS, from());
	}

	/** A field whose values are constants of {@code SortDirection}, equal to one of them. */
	public static Filter directionEqualTo() {
		return Filter.of("direction", FilterOperator.EQ, "DESC");
	}

	/** A filter on a field that is not in the white list. */
	public static Filter onUnknownField() {
		return Filter.of(unknownField(), FilterOperator.EQ, "secret");
	}

	/** Another filter on a field that is not in the white list. */
	public static Filter onAnotherUnknownField() {
		return Filter.of("email", FilterOperator.EQ, "someone@example.com");
	}

	/** A filter on the status, with an operator the status does not support. */
	public static Filter withUnsupportedOperator() {
		return Filter.of(field(), FilterOperator.CONTAINS, value());
	}

	/** A filter between two creation instants, whose second value is not an instant. */
	public static Filter withInvalidValue() {
		return Filter.of("createdAt", FilterOperator.BETWEEN, List.of(from(), invalidInstant()));
	}

	public static String field() {
		return "status";
	}

	public static String value() {
		return "PENDING";
	}

	public static List<String> twoValues() {
		return List.of("PENDING", "CONFIRMED");
	}

	/** The first instant of the filters on the creation instant, as text. */
	public static String from() {
		return FROM;
	}

	/** The second instant of a range of creation instants, as text. */
	public static String to() {
		return TO;
	}

	public static String unknownField() {
		return "password";
	}

	public static String invalidInstant() {
		return "yesterday";
	}

	public static String mixedCaseText() {
		return "Ana";
	}

	public static String textWithWildcards() {
		return "50%_off!";
	}

	/** As many distinct values as requested. */
	public static List<String> values(int count) {
		return IntStream.range(0, count).mapToObj(index -> "value-" + index).toList();
	}

}

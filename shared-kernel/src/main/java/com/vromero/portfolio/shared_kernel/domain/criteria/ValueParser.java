package com.vromero.portfolio.shared_kernel.domain.criteria;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.vromero.portfolio.shared_kernel.domain.UnknownValueException;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.id.InvalidUuidException;
import com.vromero.portfolio.shared_kernel.domain.money.InvalidCurrencyException;
import com.vromero.portfolio.shared_kernel.domain.number.InvalidDecimalException;
import com.vromero.portfolio.shared_kernel.domain.number.InvalidIntegerException;
import com.vromero.portfolio.shared_kernel.domain.time.InvalidInstantException;

/**
 * Converts the raw text of a filter value into the value a {@link ValidatedFilter} holds (ADR-0062).
 * The text is first read as the type the value object of the field takes, and then validated by the
 * value object, so every invalid value fails with a code of the domain. A text that cannot be read is
 * named after the searchable field; a value rejected by the value object is named after the value
 * object.
 * <p>
 * Each {@link SearchableField} is declared with one, for example
 * {@code ValueParser.uuid(CustomerId::of)}.
 */
@FunctionalInterface
public interface ValueParser {

	/**
	 * The value of the text of a filter on the named field.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the value is not
	 *         valid
	 */
	Object parse(String name, String text);

	/** Reads the text as a UUID and validates it with the value object, for example {@code CustomerId::of}. */
	static ValueParser uuid(Function<UUID, ? extends Value<UUID>> valueObject) {
		return (name, text) -> {
			UUID uuid;
			try {
				uuid = UUID.fromString(text);
			} catch (IllegalArgumentException malformed) {
				throw InvalidUuidException.malformed(name, text);
			}
			return valueObject.apply(uuid).value();
		};
	}

	/**
	 * Reads the text as an ISO-8601 instant and validates it with the value object, for example
	 * {@code CreatedAt::restore}.
	 */
	static ValueParser instant(Function<Instant, ? extends Value<Instant>> valueObject) {
		return (name, text) -> {
			Instant instant;
			try {
				instant = Instant.parse(text);
			} catch (DateTimeParseException malformed) {
				throw new InvalidInstantException(name, text);
			}
			return valueObject.apply(instant).value();
		};
	}

	/**
	 * Reads the text as an integer in decimal notation and validates it with the value object, for
	 * example {@code Quantity::of}.
	 */
	static ValueParser integer(Function<Integer, ? extends Value<Integer>> valueObject) {
		return (name, text) -> {
			Integer integer;
			try {
				integer = Integer.valueOf(text);
			} catch (NumberFormatException malformed) {
				throw new InvalidIntegerException(name, text);
			}
			return valueObject.apply(integer).value();
		};
	}

	/**
	 * Reads the text as a decimal in plain notation, such as {@code 12.50}, for the amount of a
	 * {@link com.vromero.portfolio.shared_kernel.domain.money.Money}. No value object validates it: an
	 * amount is only valid or not together with its currency, which is another field.
	 * <p>
	 * An exponent ({@code 1E+9}) is rejected, so that a short text cannot stand for a huge number.
	 */
	static ValueParser decimal() {
		Pattern plainNotation = Pattern.compile("-?[0-9]+(\\.[0-9]+)?");
		return (name, text) -> {
			if (!plainNotation.matcher(text).matches()) {
				throw new InvalidDecimalException(name, text);
			}
			return new BigDecimal(text);
		};
	}

	/**
	 * Reads the text as the ISO 4217 code of a currency, such as {@code EUR}, and returns the code, as
	 * entities store it.
	 */
	static ValueParser currency() {
		return (name, text) -> {
			try {
				return Currency.getInstance(text).getCurrencyCode();
			} catch (IllegalArgumentException unknown) {
				throw new InvalidCurrencyException(name, text);
			}
		};
	}

	/** Reads the text as a constant of the enum, by its exact name, and returns the constant. */
	static <E extends Enum<E>> ValueParser enumeration(Class<E> type) {
		List<String> allowed = Arrays.stream(type.getEnumConstants()).map(Enum::name).toList();
		Map<String, E> byName = Arrays.stream(type.getEnumConstants())
				.collect(Collectors.toUnmodifiableMap(Enum::name, Function.identity()));
		return (name, text) -> {
			E constant = byName.get(text);
			if (constant == null) {
				throw new UnknownValueException(name, allowed, text);
			}
			return constant;
		};
	}

}

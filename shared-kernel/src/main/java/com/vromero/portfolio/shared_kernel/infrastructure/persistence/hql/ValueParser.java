package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import com.vromero.portfolio.shared_kernel.domain.UnknownValueException;
import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.id.InvalidUuidException;
import com.vromero.portfolio.shared_kernel.domain.time.InvalidInstantException;

/**
 * Converts the raw text of a filter value into the parameter to bind (ADR-0039). The text is first
 * read as the type the value object of the field takes, and then validated by the value object, so
 * every invalid value fails with a code of the domain. A text that cannot be read is named after the
 * field of the white list; a value rejected by the value object is named after the value object.
 */
@FunctionalInterface
public interface ValueParser {

	/**
	 * The parameter to bind for the text of a value of the named field.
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
	 * Reads the text as a constant of the enum, by its exact name, and binds that name, as entities
	 * store enums as text.
	 */
	static <E extends Enum<E>> ValueParser enumeration(Class<E> type) {
		List<String> allowed = Arrays.stream(type.getEnumConstants()).map(Enum::name).toList();
		return (name, text) -> {
			if (!allowed.contains(text)) {
				throw new UnknownValueException(name, allowed, text);
			}
			return text;
		};
	}

}

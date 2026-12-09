package com.vromero.portfolio.shared_kernel.domain;

import java.util.Arrays;
import java.util.List;

/**
 * Reads the constants of enums from text, so that input received as text (ADR-0043) is validated by
 * the domain and rejected with its codes and public names (ADR-0027).
 */
public final class Enums {

	private Enums() {
	}

	/**
	 * The constant of the enum whose name is exactly the text, or {@code null} if the text is missing
	 * (ADR-0016): whether it is mandatory is decided by its holder.
	 *
	 * @param name public name of the value, used in the error (for example, {@code "criteria.sort.direction"})
	 * @throws UnknownValueException if no constant has that name
	 */
	public static <E extends Enum<E>> E of(String name, Class<E> type, String text) {
		return ValueUtils.ofNullable(text, value -> Arrays.stream(type.getEnumConstants())
				.filter(constant -> constant.name().equals(value))
				.findFirst()
				.orElseThrow(() -> new UnknownValueException(name, names(type), value)));
	}

	private static <E extends Enum<E>> List<String> names(Class<E> type) {
		return Arrays.stream(type.getEnumConstants()).map(Enum::name).toList();
	}

}

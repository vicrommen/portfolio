package com.vromero.portfolio.shared_kernel.domain;

import java.util.List;

/**
 * Validations for list values, shared by every microservice. They read the name and the list from
 * the value itself.
 */
public final class Lists {

	private Lists() {
	}

	/**
	 * Rejects the value if its list has no elements.
	 *
	 * @throws EmptyValueException if the list is empty
	 */
	public static void requireNotEmpty(Value<? extends List<?>> value) {
		if (value.value().isEmpty()) {
			throw new EmptyValueException(value.name());
		}
	}

	/**
	 * Rejects the value if any element of its list is null. The error is named after the value and
	 * the position of the element, for example {@code lines[2]}.
	 *
	 * @throws RequiredValueException if an element is null
	 */
	public static void requireNoNullElements(Value<? extends List<?>> value) {
		List<?> elements = value.value();
		for (int index = 0; index < elements.size(); index++) {
			if (elements.get(index) == null) {
				throw new RequiredValueException(value.name() + "[" + index + "]");
			}
		}
	}

}

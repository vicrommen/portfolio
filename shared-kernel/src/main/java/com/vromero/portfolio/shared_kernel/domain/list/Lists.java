package com.vromero.portfolio.shared_kernel.domain.list;

import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.RequiredValueException;
import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Validations for list values, shared by every microservice. They read the name and the list from
 * the value itself.
 */
public final class Lists {

	private Lists() {
	}

	/**
	 * Returns an immutable copy of the value's list, rejecting it if the list is null or has a null
	 * element. The list may be empty.
	 *
	 * @throws RequiredValueException if the list or one of its elements is null
	 */
	public static <T> List<T> require(Value<? extends List<T>> value) {
		Validations.requireNonNull(value);
		requireNoNullElements(value);
		return List.copyOf(value.value());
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

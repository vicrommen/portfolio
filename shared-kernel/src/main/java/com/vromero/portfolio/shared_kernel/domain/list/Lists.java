package com.vromero.portfolio.shared_kernel.domain.list;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;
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
				throw new RequiredValueException(position(value.name(), index));
			}
		}
	}

	/**
	 * Converts every element of a list, for example input into value objects, keeping their order.
	 * An element rejected by the conversion is named after the list and its position: a
	 * {@code quantity} rejected in the second element of {@code lines} becomes
	 * {@code lines[1].quantity}. A missing list gives {@code null}, and missing elements are kept as
	 * {@code null}, for the value that holds them to reject (ADR-0054).
	 *
	 * @param name public name of the list, used to name the position of a rejected element
	 * @throws InvalidValueException if an element is rejected, naming its position
	 */
	public static <T, R> List<R> convert(String name, List<T> elements, Function<? super T, ? extends R> converter) {
		if (elements == null) {
			return null;
		}
		List<R> converted = new ArrayList<>(elements.size());
		for (int index = 0; index < elements.size(); index++) {
			T element = elements.get(index);
			converted.add(element == null ? null : convert(position(name, index), element, converter));
		}
		return Collections.unmodifiableList(converted);
	}

	private static <T, R> R convert(String position, T element, Function<? super T, ? extends R> converter) {
		try {
			return converter.apply(element);
		}
		catch (InvalidValueException exception) {
			exception.nestIn(position);
			throw exception;
		}
	}

	/** The name of an element of a list, for example {@code lines[2]}. */
	private static String position(String name, int index) {
		return name + "[" + index + "]";
	}

}

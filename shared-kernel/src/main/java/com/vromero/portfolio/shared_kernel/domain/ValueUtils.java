package com.vromero.portfolio.shared_kernel.domain;

import java.util.function.Function;

import com.vromero.portfolio.shared_kernel.domain.text.Text;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.domain.text.TextValue;

/**
 * Utilities for {@link Value}. Kept apart from {@link Value} so that value objects do not inherit
 * these static methods.
 */
public final class ValueUtils {

	private ValueUtils() {
	}

	/**
	 * Applies a factory to a value, or returns {@code null} if the value is missing. Factories of
	 * single-value value objects use it, so that {@code of(null)} returns {@code null}: whether a value
	 * is mandatory is decided by its holder, which names it in its own error (ADR-0016). It is also
	 * used to convert optional input into value objects.
	 */
	public static <T, R> R ofNullable(T value, Function<T, R> factory) {
		return value == null ? null : factory.apply(value);
	}

	/**
	 * Creates a value with an explicit name and no rules of its own, to apply the shared validations
	 * to a value that is not a value object (for example, a part of a composite value object).
	 */
	public static <T> Value<T> of(String name, T value) {
		return new NamedValue<>(name, value);
	}

	/**
	 * Creates a text value with an explicit name and size, validated like any {@link TextValue}, to
	 * validate a text that is not a value object (for example, the input of a factory method).
	 */
	public static TextValue of(String name, String value, TextSize size) {
		NamedText text = new NamedText(name, value, size);
		Text.require(text);
		return text;
	}

	/** Value created by {@link #of(String, Object)}: its name is given, not read from an annotation. */
	private static final class NamedValue<T> extends Value<T> {

		private final String name;

		private NamedValue(String name, T value) {
			super(value);
			this.name = name;
		}

		@Override
		protected void validate() {
			// No rules of its own: the shared validations are applied by the caller.
		}

		@Override
		public String name() {
			return name;
		}

	}

	/**
	 * Text value created by {@link #of(String, String, TextSize)}. Its name and size are fields, which
	 * are not set yet while the constructor of {@link Value} runs, so it is validated by the factory
	 * method once created.
	 */
	private static final class NamedText extends TextValue {

		private final String name;
		private final TextSize size;

		private NamedText(String name, String value, TextSize size) {
			super(value);
			this.name = name;
			this.size = size;
		}

		@Override
		protected void validate() {
			// Validated by the factory method, once the name and size are set.
		}

		@Override
		public String name() {
			return name;
		}

		@Override
		protected TextSize size() {
			return size;
		}

	}

}

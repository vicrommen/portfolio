package com.vromero.portfolio.shared_kernel.domain;

/**
 * Reads the public name of a value object from its {@link ValueObjectName} annotation.
 */
public final class ValueObjectNames {

	private ValueObjectNames() {
	}

	/**
	 * Returns the public name of the type.
	 *
	 * @throws IllegalStateException if the type is not annotated with {@link ValueObjectName}, which
	 * is a programming error
	 */
	public static String of(Class<?> type) {
		ValueObjectName name = type.getAnnotation(ValueObjectName.class);
		if (name == null) {
			throw new IllegalStateException(type.getName() + " must be annotated with @ValueObjectName");
		}
		return name.value();
	}

}

package com.vromero.portfolio.shared_kernel.domain.text;

import com.vromero.portfolio.shared_kernel.domain.Value;

/**
 * Base class of text value objects. The value is stored without surrounding whitespace, and
 * validated with {@link Text}, which reads the name, value and size from the value object itself.
 */
public abstract class TextValue extends Value<String> {

	protected TextValue(String value) {
		super(value);
	}

	/** Standard size of the text. Must return a constant (see {@link Value}). */
	protected abstract TextSize size();

	@Override
	protected String normalize(String value) {
		return value == null ? null : value.strip();
	}

	@Override
	protected void validate() {
		Text.require(this);
	}

}

package com.vromero.portfolio.shared_kernel.domain.text;

/**
 * Base class of short text value objects: {@link TextSize#SHORT}.
 */
public abstract class ShortText extends TextValue {

	protected ShortText(String value) {
		super(value);
	}

	@Override
	protected final TextSize size() {
		return TextSize.SHORT;
	}

}

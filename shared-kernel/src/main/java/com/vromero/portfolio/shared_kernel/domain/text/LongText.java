package com.vromero.portfolio.shared_kernel.domain.text;

/**
 * Base class of long text value objects: {@link TextSize#LONG}.
 */
public abstract class LongText extends TextValue {

	protected LongText(String value) {
		super(value);
	}

	@Override
	protected final TextSize size() {
		return TextSize.LONG;
	}

}

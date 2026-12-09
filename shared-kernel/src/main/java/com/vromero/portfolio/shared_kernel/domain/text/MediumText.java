package com.vromero.portfolio.shared_kernel.domain.text;

/**
 * Base class of medium text value objects: {@link TextSize#MEDIUM}.
 */
public abstract class MediumText extends TextValue {

	protected MediumText(String value) {
		super(value);
	}

	@Override
	protected final TextSize size() {
		return TextSize.MEDIUM;
	}

}

package com.vromero.portfolio.catalog_service.product.domain.detail;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.text.LongText;

/**
 * Description of a product, as it is shown in the catalog. It may span several lines.
 */
@ValueObjectName("description")
public final class Description extends LongText {

	private Description(String value) {
		super(value);
	}

	/** Creates it from its value, or returns {@code null} if the value is missing (ADR-0054). */
	public static Description of(String value) {
		return ValueUtils.ofNullable(value, Description::new);
	}

}

package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import java.util.UUID;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Creates {@link ProductId} instances and product id inputs for tests. Raw values come from the shared
 * {@link IdMother}, so every identifier in the platform is tested with the same inputs.
 */
public final class ProductIdMother {

	private ProductIdMother() {
	}

	public static ProductId random() {
		return ProductId.of(IdMother.validValue());
	}

	public static ProductId withValue(UUID value) {
		return ProductId.of(value);
	}

	/** An id that holds the given number, so that the ids of several numbers sort as their numbers. */
	public static ProductId numbered(int number) {
		return withValue(IdMother.numberedValue(number));
	}

	public static UUID validValue() {
		return IdMother.validValue();
	}

	public static UUID nonVersion4Value() {
		return IdMother.nonVersion4Value();
	}

}

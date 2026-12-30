package com.vromero.portfolio.inventory_service.utils.assertions.adjustment.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.AdjustmentChangeResponse;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.AdjustmentResponse;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;

/**
 * Reusable assertions for {@link AdjustmentResponse}.
 */
public final class AdjustmentResponseAssertions {

	private AdjustmentResponseAssertions() {
	}

	/** The response represents the adjustment: the value of every part, with its changes sorted by product. */
	public static void assertRepresents(Adjustment expected, AdjustmentResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.id()).isEqualTo(expected.id().value());
		assertThat(actual.status()).isEqualTo(expected.status().name());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt().value());
		assertThat(actual.changes()).extracting(AdjustmentChangeResponse::productId)
				.containsExactlyInAnyOrderElementsOf(
						expected.changes().productIds().stream().map(ProductId::value).toList());
		assertThat(actual.changes()).extracting(change -> change.productId().toString()).isSorted();
		assertThat(actual.changes()).allSatisfy(change -> assertThat(change.change())
				.isEqualTo(expected.changes().changeOf(ProductId.of(change.productId())).value()));
	}

}

package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.api.rest.adjust.RepeatedProductExceptionAssertions.assertRejectedAsRepeated;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.api.rest.adjust.AdjustStocksChangeRequestMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.api.rest.adjust.AdjustStocksRequestMother;

class AdjustStocksRequestTest {

	@Test
	void convertsEveryAdjustmentIntoTheChangeOfItsProduct() {
		// Given the adjustments of two products
		AdjustStocksChangeRequest first = AdjustStocksChangeRequestMother.random();
		AdjustStocksChangeRequest second = AdjustStocksChangeRequestMother
				.withChange(AdjustStocksChangeRequestMother.random(), -3);

		// When they are converted into the changes of the use case
		Map<UUID, Integer> changes = AdjustStocksRequestMother.of(first, second).toChanges();

		// Then each product has its change, in the same order
		assertThat(changes).containsExactly(entry(first.productId(), first.change()), entry(second.productId(), -3));
	}

	@Test
	void createsNothingFromMissingAdjustments() {
		// When a request without adjustments is converted
		// Then there are no changes, for the use case to reject as mandatory
		assertNothingCreatedFromNull(() -> AdjustStocksRequestMother.withoutAdjustments().toChanges());
	}

	@Test
	void keepsAMissingAdjustmentAsOneWithoutProductForTheUseCaseToReject() {
		// Given a request where the second adjustment is missing
		AdjustStocksRequest request = AdjustStocksRequestMother.of(AdjustStocksChangeRequestMother.random(), null);

		// When it is converted
		// Then it is kept without product nor change
		assertThat(request.toChanges()).hasSize(2).containsEntry(null, null);
	}

	@Test
	void keepsAMissingProductForTheUseCaseToReject() {
		// Given two adjustments without product
		AdjustStocksChangeRequest withoutProduct = AdjustStocksChangeRequestMother
				.withProductId(AdjustStocksChangeRequestMother.random(), null);
		AdjustStocksRequest request = AdjustStocksRequestMother.of(withoutProduct, withoutProduct);

		// When they are converted
		// Then the missing product is kept, and not taken for a repeated one
		assertThat(request.toChanges()).containsOnlyKeys((UUID) null);
	}

	@Test
	void rejectsARepeatedProduct() {
		// Given two adjustments of the same product
		AdjustStocksChangeRequest adjustment = AdjustStocksChangeRequestMother.random();
		AdjustStocksRequest request = AdjustStocksRequestMother.of(adjustment,
				AdjustStocksChangeRequestMother.withChange(adjustment, -1));

		// When they are converted
		// Then they are rejected, instead of losing one of them
		assertRejectedAsRepeated(adjustment.productId(), request::toChanges);
	}

}

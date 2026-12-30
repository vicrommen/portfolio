package com.vromero.portfolio.inventory_service.utils.assertions.adjustment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException;

/**
 * Reusable checks for {@link StockChanges}.
 */
public final class StockChangesAssertions {

	private StockChangesAssertions() {
	}

	public static void assertChangesOnly(List<Stock> expected, StockChanges actual) {
		assertThat(actual.productIds()).containsExactlyInAnyOrderElementsOf(expected.stream().map(Stock::id).toList());
	}

	public static void assertHasChange(int expected, Stock stock, StockChanges actual) {
		assertThat(actual.changeOf(stock.id()).value()).isEqualTo(expected);
	}

	public static void assertRejectedAsWithoutStock(ProductId productId, ThrowingCallable validation) {
		assertThatThrownBy(validation)
				.isInstanceOf(StockNotFoundException.class)
				.hasMessage("stock does not exist for products: " + productId);
	}

}

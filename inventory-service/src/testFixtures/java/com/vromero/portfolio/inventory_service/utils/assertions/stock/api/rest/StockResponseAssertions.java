package com.vromero.portfolio.inventory_service.utils.assertions.stock.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StockResponse;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;
import com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.PageResponseAssertions;

/**
 * Reusable assertions for {@link StockResponse}.
 */
public final class StockResponseAssertions {

	private static final ParameterizedTypeReference<PageResponse<StockResponse>> PAGE_OF_STOCKS =
			new ParameterizedTypeReference<>() {
			};

	private StockResponseAssertions() {
	}

	/** The response represents the stock: the value of every part. */
	public static void assertRepresents(Stock expected, StockResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.productId()).isEqualTo(expected.id().value());
		assertThat(actual.productName()).isEqualTo(expected.productName().value());
		assertThat(actual.quantity()).isEqualTo(expected.available().value());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt().value());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt().value());
	}

	/**
	 * The response answers the page of stocks: {@code 200 OK}, as JSON, without an {@code ETag}, and each
	 * stock represented by the response in the same position, with the same page, size, total of items
	 * and number of pages.
	 */
	public static void assertAnswersPage(Page<Stock> expected, ResponseSpec actual) {
		PageResponseAssertions.assertAnswers(expected, actual, PAGE_OF_STOCKS,
				StockResponseAssertions::assertRepresents);
	}

}

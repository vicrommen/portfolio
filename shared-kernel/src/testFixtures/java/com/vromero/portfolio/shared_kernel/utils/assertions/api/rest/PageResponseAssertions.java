package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.function.BiConsumer;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;

/**
 * Reusable assertions for {@link PageResponse}.
 */
public final class PageResponseAssertions {

	private PageResponseAssertions() {
	}

	/**
	 * The response answers the page: {@code 200 OK}, as JSON, without an {@code ETag}, since the results
	 * of a search have no version (ADR-0048), and a body that represents the page
	 * ({@link #assertRepresents}). The body is read only once the status is checked, so an error fails
	 * with its status.
	 *
	 * @param type the type of the body, a page of the responses of the items
	 * @param itemAssertion checks that a response represents an item, expected then actual
	 */
	public static <T, R> void assertAnswers(Page<T> expected, ResponseSpec actual,
			ParameterizedTypeReference<PageResponse<R>> type, BiConsumer<? super T, ? super R> itemAssertion) {
		actual.expectStatus().isOk()
				.expectHeader().contentType(MediaType.APPLICATION_JSON)
				.expectHeader().doesNotExist(HttpHeaders.ETAG);
		assertRepresents(expected, actual.expectBody(type).returnResult().getResponseBody(), itemAssertion);
	}

	/**
	 * The response represents the page: the same number of items, each one represented by the item of
	 * the response in the same position, as checked by the given assertion, the same page, size and
	 * total of items, and the number of pages those items fill, counting a partial last page.
	 *
	 * @param itemAssertion checks that a response represents an item, expected then actual (for
	 * example, {@code OrderResponseAssertions::assertRepresents})
	 */
	public static <T, R> void assertRepresents(Page<T> expected, PageResponse<R> actual,
			BiConsumer<? super T, ? super R> itemAssertion) {
		assertThat(actual).isNotNull();
		assertThat(actual.items()).hasSameSizeAs(expected.items());
		for (int index = 0; index < expected.items().size(); index++) {
			itemAssertion.accept(expected.items().get(index), actual.items().get(index));
		}
		assertThat(actual.page()).isEqualTo(expected.page());
		assertThat(actual.size()).isEqualTo(expected.size());
		assertThat(actual.totalItems()).isEqualTo(expected.totalItems());
		assertThat(actual.totalPages()).isEqualTo((expected.totalItems() + expected.size() - 1) / expected.size());
	}

}

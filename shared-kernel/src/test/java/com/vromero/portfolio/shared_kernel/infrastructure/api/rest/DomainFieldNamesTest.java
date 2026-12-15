package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

class DomainFieldNamesTest {

	private final DomainFieldNames names = new DomainFieldNames();

	@Test
	void translatesAnAnnotatedSegmentKeepingItsPosition() {
		// Given a request whose lines name their price unitPrice
		MockHttpServletRequest request = requestServedBy("place", SampleRequest.class);

		// When the domain name of the amount of the price of the second line is translated
		String path = names.toRequestPath("lines[1].price.amount", request);

		// Then the price is named as in the JSON, and the rest of the path is kept
		assertThat(path).isEqualTo("lines[1].unitPrice.amount");
	}

	@Test
	void translatesAnyOfTheDomainNamesOfASegment() {
		// Given a request whose unit price has several domain names
		MockHttpServletRequest request = requestServedBy("place", SampleRequest.class);

		// When the second domain name is translated
		String path = names.toRequestPath("lines[0].cost", request);

		// Then it is named as in the JSON too
		assertThat(path).isEqualTo("lines[0].unitPrice");
	}

	@Test
	void keepsTheSegmentsWithoutAnnotation() {
		// Given a request whose quantity has the same name in the domain
		MockHttpServletRequest request = requestServedBy("place", SampleRequest.class);

		// When its domain name is translated
		String path = names.toRequestPath("lines[0].quantity", request);

		// Then it is kept
		assertThat(path).isEqualTo("lines[0].quantity");
	}

	@Test
	void keepsANameThatIsNotInTheBody() {
		// Given a request
		MockHttpServletRequest request = requestServedBy("place", SampleRequest.class);

		// When a name that the body does not have is translated
		String path = names.toRequestPath("lines[0].price.total", request);

		// Then it is kept as the domain gives it
		assertThat(path).isEqualTo("lines[0].price.total");
	}

	@Test
	void keepsANameDeeperThanTheBody() {
		// Given a request whose quantity is a number
		MockHttpServletRequest request = requestServedBy("place", SampleRequest.class);

		// When a name inside the quantity is translated
		String path = names.toRequestPath("lines[0].quantity.value", request);

		// Then it is kept as the domain gives it
		assertThat(path).isEqualTo("lines[0].quantity.value");
	}

	@Test
	void keepsAPositionOfAValueThatIsNotAList() {
		// Given a request whose quantity is not a list
		MockHttpServletRequest request = requestServedBy("place", SampleRequest.class);

		// When a position of the quantity is translated
		String path = names.toRequestPath("lines[0].quantity[1]", request);

		// Then it is kept as the domain gives it
		assertThat(path).isEqualTo("lines[0].quantity[1]");
	}

	@Test
	void keepsTheNameOfARequestWithoutBody() {
		// Given a request served by a handler without a body
		MockHttpServletRequest request = requestServedBy("search", String.class);

		// When a name is translated
		String path = names.toRequestPath("criteria.filter.field", request);

		// Then it is kept as the domain gives it
		assertThat(path).isEqualTo("criteria.filter.field");
	}

	@Test
	void keepsTheNameOfARequestWithoutHandler() {
		// Given a request that no handler served
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/samples");

		// When a name is translated
		String path = names.toRequestPath("lines[0].price", request);

		// Then it is kept as the domain gives it
		assertThat(path).isEqualTo("lines[0].price");
	}

	@Test
	void refusesTwoComponentsWithTheSameDomainName() {
		// Given a request whose record gives the same domain name to two components
		MockHttpServletRequest request = requestServedBy("ambiguous", AmbiguousRequest.class);

		// When a name is translated
		// Then it is refused as a programming error
		assertThatIllegalStateException().isThrownBy(() -> names.toRequestPath("price", request));
	}

	/** A request served by the given method of {@link SampleController}. */
	private static MockHttpServletRequest requestServedBy(String method, Class<?> parameterType) {
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/samples");
		try {
			HandlerMethod handler = new HandlerMethod(new SampleController(), method, parameterType);
			request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, handler);
		}
		catch (NoSuchMethodException exception) {
			throw new IllegalStateException(exception);
		}
		return request;
	}

	record SampleRequest(List<SampleLineRequest> lines) {
	}

	record SampleLineRequest(@DomainName({ "price", "cost" }) SampleMoneyRequest unitPrice, Integer quantity) {
	}

	record SampleMoneyRequest(BigDecimal amount, String currency) {
	}

	record AmbiguousRequest(BigDecimal price, @DomainName("price") BigDecimal unitPrice) {
	}

	static class SampleController {

		public void place(@RequestBody SampleRequest request) {
		}

		public void search(String criteria) {
		}

		public void ambiguous(@RequestBody AmbiguousRequest request) {
		}

	}

}

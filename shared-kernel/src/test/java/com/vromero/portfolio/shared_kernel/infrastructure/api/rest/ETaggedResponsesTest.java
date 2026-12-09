package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

class ETaggedResponsesTest {

	private static final Version VERSION = Version.of(3L);
	private static final String BODY = "resource";

	private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new SampleController()).build();

	@Test
	void okCarriesTheResourceAndItsETag() {
		// When a resource is answered
		ResponseEntity<String> response = ETaggedResponses.ok(VERSION, BODY);

		// Then the response is OK, with the resource and the ETag of its version
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).isEqualTo(BODY);
		assertThat(response.getHeaders().getETag()).isEqualTo("\"3\"");
	}

	@Test
	void createdCarriesTheResourceItsLocationAndItsETag() {
		// Given the location of a new resource
		URI location = URI.create("/api/v1/samples/1");

		// When the new resource is answered
		ResponseEntity<String> response = ETaggedResponses.created(location, VERSION, BODY);

		// Then the response is created, with the resource, its location and the ETag of its version
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		assertThat(response.getBody()).isEqualTo(BODY);
		assertThat(response.getHeaders().getLocation()).isEqualTo(location);
		assertThat(response.getHeaders().getETag()).isEqualTo("\"3\"");
	}

	@Test
	void aReadOfTheSameVersionIsNotModified() throws Exception {
		// When a client that already has the version of a resource reads it again
		// Then the response is not modified, without the resource
		MockHttpServletResponse response = readWithIfNoneMatch("\"3\"");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.NOT_MODIFIED.value());
		assertThat(response.getHeader(HttpHeaders.ETAG)).isEqualTo("\"3\"");
		assertThat(response.getContentAsString()).isEmpty();
	}

	@Test
	void aReadOfAnotherVersionCarriesTheResource() throws Exception {
		// When a client that has another version of a resource reads it again
		// Then the response is OK, with the resource and the ETag of its current version
		MockHttpServletResponse response = readWithIfNoneMatch("\"2\"");

		assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
		assertThat(response.getHeader(HttpHeaders.ETAG)).isEqualTo("\"3\"");
		assertThat(response.getContentAsString()).isEqualTo(BODY);
	}

	private MockHttpServletResponse readWithIfNoneMatch(String eTag) throws Exception {
		return mvc.perform(get("/sample").header(HttpHeaders.IF_NONE_MATCH, eTag)).andReturn().getResponse();
	}

	@RestController
	private static final class SampleController {

		@GetMapping("/sample")
		ResponseEntity<String> read() {
			return ETaggedResponses.ok(VERSION, BODY);
		}

	}

}

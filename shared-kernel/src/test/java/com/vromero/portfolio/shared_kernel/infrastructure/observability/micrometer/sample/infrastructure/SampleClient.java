package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer.sample.infrastructure;

import org.springframework.stereotype.Service;

/** A service of a sample microservice outside its application layer: not a use case, so not observed. */
@Service
public class SampleClient {

	public String call() {
		return "called";
	}

}

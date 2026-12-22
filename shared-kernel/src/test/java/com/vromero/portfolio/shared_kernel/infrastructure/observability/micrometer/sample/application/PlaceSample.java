package com.vromero.portfolio.shared_kernel.infrastructure.observability.micrometer.sample.application;

import org.springframework.stereotype.Service;

/** A use case of a sample microservice: an application service, observed by the aspect. */
@Service
public class PlaceSample {

	/**
	 * @throws IllegalArgumentException if the name is missing, as a use case rejects its input
	 */
	public String place(String name) {
		if (name == null) {
			throw new IllegalArgumentException("name must not be null");
		}
		return "placed " + name;
	}

}

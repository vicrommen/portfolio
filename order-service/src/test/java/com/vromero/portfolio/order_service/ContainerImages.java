package com.vromero.portfolio.order_service;

import org.testcontainers.utility.DockerImageName;

/**
 * Single source of truth for the container images used by tests and by {@code bootTestRun}.
 */
final class ContainerImages {

	static final DockerImageName POSTGRES = DockerImageName.parse("postgres:18");

	private ContainerImages() {
	}

}

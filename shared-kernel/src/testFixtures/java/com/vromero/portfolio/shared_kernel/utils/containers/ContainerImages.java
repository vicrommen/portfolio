package com.vromero.portfolio.shared_kernel.utils.containers;

/**
 * Images of the containers of the shared kernel's own integration tests (ADR-0013), pinned to the same
 * versions as those of the microservices (ADR-0010).
 */
public final class ContainerImages {

	public static final String POSTGRES = "postgres:18";

	private ContainerImages() {
	}

}

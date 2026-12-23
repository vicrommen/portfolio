package com.vromero.portfolio.inventory_service.utils.containers;

/**
 * Single source of truth for the container images used by the integration and end-to-end tests and
 * by {@code bootTestRun} (ADR-0010, ADR-0013). Images are plain names, so the fixtures do not depend
 * on Testcontainers.
 */
public final class ContainerImages {

	public static final String POSTGRES = "postgres:18";

	public static final String KEYCLOAK = "quay.io/keycloak/keycloak:26.8";

	private ContainerImages() {
	}

}

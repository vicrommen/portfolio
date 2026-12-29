package com.vromero.portfolio.order_service;

import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;

import com.vromero.portfolio.order_service.utils.containers.ContainerImages;
import com.vromero.portfolio.shared_kernel.utils.security.PortfolioRealmContainer;

/**
 * Runs the service with its infrastructure for local development, with {@code ./gradlew bootTestRun}
 * (ADR-0012): its database, from {@link TestcontainersConfiguration}, and Keycloak with the realm of the
 * Compose environment, which issues the access tokens of its API.
 * <p>
 * Keycloak is started before the application, not as a bean: Spring Boot decides whether the service
 * validates tokens from its properties ({@code issuer-uri}, {@code jwk-set-uri}) before any bean is
 * created, so they are passed as arguments.
 */
public class TestOrderServiceApplication {

	private static final Logger LOGGER = LoggerFactory.getLogger(TestOrderServiceApplication.class);

	/** catalog-service in the Compose environment. Nothing is started here for it. */
	private static final String CATALOG_URL = "http://localhost:8082";

	public static void main(String[] args) {
		PortfolioRealmContainer keycloak = new PortfolioRealmContainer(ContainerImages.KEYCLOAK);
		keycloak.start();
		LOGGER.info("Access tokens issued by {} (users admin, alice and bob, and the secret of "
				+ "portfolio-service: all {})", keycloak.issuerUri(), PortfolioRealmContainer.PASSWORD);
		SpringApplication.from(OrderServiceApplication::main)
				.with(TestcontainersConfiguration.class)
				.run(withOtherServices(args, keycloak));
	}

	private static String[] withOtherServices(String[] args, PortfolioRealmContainer keycloak) {
		return Stream.concat(Stream.of(args), Stream.of(
				"--spring.security.oauth2.resourceserver.jwt.issuer-uri=" + keycloak.issuerUri(),
				"--spring.security.oauth2.resourceserver.jwt.jwk-set-uri=" + keycloak.jwkSetUri(),
				"--catalog-service.url=" + CATALOG_URL))
				.toArray(String[]::new);
	}

}

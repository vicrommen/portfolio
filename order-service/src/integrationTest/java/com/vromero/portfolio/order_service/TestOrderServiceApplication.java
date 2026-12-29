package com.vromero.portfolio.order_service;

import java.util.List;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.utils.catalog.CatalogServer;
import com.vromero.portfolio.order_service.utils.containers.ContainerImages;
import com.vromero.portfolio.order_service.utils.mothers.order.place.CatalogProductMother;
import com.vromero.portfolio.shared_kernel.utils.security.PortfolioRealmContainer;

/**
 * Runs the service with its infrastructure for local development, with {@code ./gradlew bootTestRun}
 * (ADR-0012): its database, from {@link TestcontainersConfiguration}, and Keycloak with the realm of the
 * Compose environment, which issues the access tokens of its API.
 * <p>
 * Keycloak is started before the application, not as a bean: Spring Boot decides whether the service
 * validates tokens from its properties ({@code issuer-uri}, {@code jwk-set-uri}) before any bean is
 * created, so they are passed as arguments.
 * <p>
 * The catalog is another service, so it is mocked by {@link CatalogServer}, with a few products whose ids
 * are logged: orders can be placed with them.
 */
public class TestOrderServiceApplication {

	private static final Logger LOGGER = LoggerFactory.getLogger(TestOrderServiceApplication.class);

	public static void main(String[] args) {
		PortfolioRealmContainer keycloak = new PortfolioRealmContainer(ContainerImages.KEYCLOAK);
		keycloak.start();
		LOGGER.info("Access tokens issued by {} (users admin, alice and bob, and the secret of "
				+ "portfolio-service: all {})", keycloak.issuerUri(), PortfolioRealmContainer.PASSWORD);
		CatalogServer catalog = catalog();
		SpringApplication.from(OrderServiceApplication::main)
				.with(TestcontainersConfiguration.class)
				.run(withOtherServices(args, keycloak, catalog));
	}

	private static CatalogServer catalog() {
		CatalogServer catalog = CatalogServer.start();
		CatalogProduct[] products = { CatalogProductMother.random(), CatalogProductMother.random(),
				CatalogProductMother.inYen() };
		catalog.answerProducts(products);
		LOGGER.info("Products available in the mocked catalog: {}", List.of(products));
		return catalog;
	}

	private static String[] withOtherServices(String[] args, PortfolioRealmContainer keycloak,
			CatalogServer catalog) {
		return Stream.concat(Stream.of(args), Stream.of(
				"--spring.security.oauth2.resourceserver.jwt.issuer-uri=" + keycloak.issuerUri(),
				"--spring.security.oauth2.resourceserver.jwt.jwk-set-uri=" + keycloak.jwkSetUri(),
				"--catalog-service.url=" + catalog.url()))
				.toArray(String[]::new);
	}

}

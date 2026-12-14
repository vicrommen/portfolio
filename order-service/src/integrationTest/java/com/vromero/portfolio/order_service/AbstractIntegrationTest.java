package com.vromero.portfolio.order_service;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.vromero.portfolio.order_service.utils.containers.ContainerImages;

/**
 * Base class for integration and end-to-end tests.
 * <p>
 * Containers are singletons: they are started once per JVM in a static initializer and shared by
 * every subclass and every Spring test context, even when subclasses use different configurations
 * (mocks, properties, profiles). They are not tied to the lifecycle of a test class or a Spring
 * context; Testcontainers (Ryuk) removes them when the JVM exits.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(ContainerImages.POSTGRES);

	static {
		Startables.deepStart(POSTGRES).join();
	}

}

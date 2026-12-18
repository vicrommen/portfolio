package com.vromero.portfolio.shared_kernel;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.vromero.portfolio.shared_kernel.testapplication.SharedKernelTestApplication;
import com.vromero.portfolio.shared_kernel.utils.containers.ContainerImages;

/**
 * Base class for the shared kernel's own integration tests (ADR-0013): its adapters against their real
 * infrastructure, in containers started once per JVM and shared by every subclass and Spring context.
 * The shared kernel has no API, so the application starts without a web server.
 */
@SpringBootTest(classes = SharedKernelTestApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
public abstract class AbstractIntegrationTest {

	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(ContainerImages.POSTGRES);

	static {
		Startables.deepStart(POSTGRES).join();
	}

}

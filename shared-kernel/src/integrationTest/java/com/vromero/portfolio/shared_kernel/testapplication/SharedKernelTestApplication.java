package com.vromero.portfolio.shared_kernel.testapplication;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application of the shared kernel's own integration tests: the Spring Boot auto-configurations that
 * a microservice gets (JPA, Flyway) and those of the features under test (outbox, inbox).
 * <p>
 * It lives in its own package, outside the packages of the shared kernel, as the application of a
 * microservice does: the features register their own packages, and an application package that
 * contained them would register them twice.
 */
@SpringBootApplication
public class SharedKernelTestApplication {
}

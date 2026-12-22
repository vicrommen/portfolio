package com.vromero.portfolio.shared_kernel.infrastructure.observability.opentelemetry;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import io.opentelemetry.api.OpenTelemetry;

/**
 * Sends the logs of every microservice that requires the {@code spring} feature of the shared kernel to
 * OpenTelemetry, without any code or Logback configuration in the microservice: Spring Boot exports
 * the logs it receives through OTLP, but installs no appender in Logback.
 * <p>
 * Applies only to the microservices that have Logback and the OpenTelemetry appender of Logback
 * ({@code io.opentelemetry.instrumentation:opentelemetry-logback-appender-1.0}), and once Spring Boot has
 * created the OpenTelemetry SDK. Where the logs are exported to is set by the properties of Spring Boot
 * ({@code management.opentelemetry.logging.export.otlp.endpoint}, or the common
 * {@code management.opentelemetry.otlp.endpoint}); without them, the logs are not exported. The installer
 * can be replaced by one of the microservice.
 */
@AutoConfiguration(afterName = "org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration")
@ConditionalOnClass(name = {
		"ch.qos.logback.classic.LoggerContext",
		"io.opentelemetry.api.OpenTelemetry",
		"io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender" })
public class OpenTelemetryLoggingAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnBean(OpenTelemetry.class)
	OpenTelemetryLogbackAppenderInstaller openTelemetryLogbackAppenderInstaller(OpenTelemetry openTelemetry) {
		return new OpenTelemetryLogbackAppenderInstaller(openTelemetry);
	}

}

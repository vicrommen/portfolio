package com.vromero.portfolio.shared_kernel.infrastructure.observability.opentelemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.core.Appender;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.logs.export.SimpleLogRecordProcessor;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;

class OpenTelemetryLogbackAppenderInstallerTest {

	private final InMemoryLogRecordExporter exporter = InMemoryLogRecordExporter.create();

	private final OpenTelemetrySdk openTelemetry = OpenTelemetrySdk.builder()
			.setLoggerProvider(SdkLoggerProvider.builder()
					.addLogRecordProcessor(SimpleLogRecordProcessor.create(exporter))
					.build())
			.build();

	@AfterEach
	void removeTheAppender() {
		rootLogger().detachAppender(OpenTelemetryLogbackAppenderInstaller.APPENDER_NAME);
		openTelemetry.close();
	}

	@Test
	void sendsTheLogsWrittenWithSlf4jToOpenTelemetry() {
		// Given the appender installed with an OpenTelemetry SDK
		new OpenTelemetryLogbackAppenderInstaller(openTelemetry).afterPropertiesSet();

		// When a log is written with SLF4J, as the microservices write them
		LoggerFactory.getLogger(OpenTelemetryLogbackAppenderInstallerTest.class).info("Order {} placed", "42");

		// Then OpenTelemetry receives it, with its message and logger
		assertThat(exporter.getFinishedLogRecordItems())
				.filteredOn(log -> log.getInstrumentationScopeInfo().getName()
						.equals(OpenTelemetryLogbackAppenderInstallerTest.class.getName()))
				.extracting(log -> log.getBodyValue().asString())
				.containsExactly("Order 42 placed");
	}

	@Test
	void addsTheAppenderOnlyOnce() {
		// Given the appender installed once
		new OpenTelemetryLogbackAppenderInstaller(openTelemetry).afterPropertiesSet();

		// When it is installed again, as an earlier context of the same JVM would
		new OpenTelemetryLogbackAppenderInstaller(openTelemetry).afterPropertiesSet();

		// Then the root logger has a single OpenTelemetry appender, so each log is sent once
		assertThat(openTelemetryAppenders()).hasSize(1);
	}

	@Test
	void keepsTheTraceContextOfTheLog() {
		// Given the appender installed with an OpenTelemetry SDK
		new OpenTelemetryLogbackAppenderInstaller(openTelemetry).afterPropertiesSet();

		// When a log is written inside a span
		var span = openTelemetry.getTracer("test").spanBuilder("use case").startSpan();
		try (var scope = span.makeCurrent()) {
			LoggerFactory.getLogger(OpenTelemetryLogbackAppenderInstallerTest.class).info("Inside the span");
		}
		finally {
			span.end();
		}

		// Then it is sent with the trace and span it was written in
		LogRecordData log = exporter.getFinishedLogRecordItems().getLast();
		assertThat(log.getSpanContext().getTraceId()).isEqualTo(span.getSpanContext().getTraceId());
		assertThat(log.getSpanContext().getSpanId()).isEqualTo(span.getSpanContext().getSpanId());
	}

	private static List<Appender<?>> openTelemetryAppenders() {
		List<Appender<?>> found = new ArrayList<>();
		rootLogger().iteratorForAppenders().forEachRemaining(appender -> {
			if (appender instanceof OpenTelemetryAppender) {
				found.add(appender);
			}
		});
		return found;
	}

	private static Logger rootLogger() {
		return ((LoggerContext) LoggerFactory.getILoggerFactory()).getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
	}

}

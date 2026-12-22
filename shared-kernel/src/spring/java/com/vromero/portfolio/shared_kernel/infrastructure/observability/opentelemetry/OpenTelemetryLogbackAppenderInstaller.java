package com.vromero.portfolio.shared_kernel.infrastructure.observability.opentelemetry;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;

/**
 * Sends the logs of the microservice, written with SLF4J and Logback as usual, to OpenTelemetry: adds
 * the OpenTelemetry appender of Logback to the root logger, next to the appenders of Spring Boot, and
 * gives it the OpenTelemetry SDK of the application, which exports them like the traces and metrics.
 * <p>
 * The appender is added only once: when the root logger already has one (for example, declared by the
 * microservice in its {@code logback-spring.xml}, or by an earlier context of the same JVM), that one is
 * kept and only receives the SDK. Logs written before the SDK is installed are not sent.
 */
class OpenTelemetryLogbackAppenderInstaller implements InitializingBean {

	/** The name of the appender, as Logback lists it. */
	static final String APPENDER_NAME = "OPENTELEMETRY";

	private final OpenTelemetry openTelemetry;

	OpenTelemetryLogbackAppenderInstaller(OpenTelemetry openTelemetry) {
		this.openTelemetry = openTelemetry;
	}

	@Override
	public void afterPropertiesSet() {
		Logger root = rootLogger();
		if (!hasOpenTelemetryAppender(root)) {
			root.addAppender(newAppender(root.getLoggerContext()));
		}
		OpenTelemetryAppender.install(openTelemetry);
	}

	private static Logger rootLogger() {
		LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
		return context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
	}

	private static boolean hasOpenTelemetryAppender(Logger root) {
		var appenders = root.iteratorForAppenders();
		while (appenders.hasNext()) {
			if (appenders.next() instanceof OpenTelemetryAppender) {
				return true;
			}
		}
		return false;
	}

	private static OpenTelemetryAppender newAppender(LoggerContext context) {
		OpenTelemetryAppender appender = new OpenTelemetryAppender();
		appender.setName(APPENDER_NAME);
		appender.setContext(context);
		appender.start();
		return appender;
	}

}

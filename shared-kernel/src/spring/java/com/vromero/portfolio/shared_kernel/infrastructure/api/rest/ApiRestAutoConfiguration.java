package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.time.Clock;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vromero.portfolio.shared_kernel.infrastructure.time.ClockAutoConfiguration;

/**
 * Registers the standard error responses (ADR-0046) and the JSON types of the APIs (ADR-0053) in every
 * servlet microservice that requires the {@code spring} feature of the shared kernel, without any
 * configuration on its side. The handlers stamp their error ids with the clock of
 * {@link ClockAutoConfiguration}.
 */
@AutoConfiguration(after = ClockAutoConfiguration.class)
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnClass(name = {
		"org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler",
		"tools.jackson.databind.exc.MismatchedInputException" })
public class ApiRestAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	ApiExceptionHandler apiExceptionHandler(Clock clock) {
		return new ApiExceptionHandler(clock);
	}

	/** The JSON types of the APIs (ADR-0053), in the microservices whose mapper is built by Spring Boot. */
	@Configuration(proxyBeanMethods = false)
	@ConditionalOnClass(name = "org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer")
	static class JsonConfiguration {

		@Bean
		@ConditionalOnMissingBean
		ApiJsonMapperBuilderCustomizer apiJsonMapperBuilderCustomizer() {
			return new ApiJsonMapperBuilderCustomizer();
		}

	}

	/** Only in the microservices that run on Tomcat. */
	@Configuration(proxyBeanMethods = false)
	@ConditionalOnClass(name = "org.springframework.boot.tomcat.TomcatConnectorCustomizer")
	static class TomcatConfiguration {

		@Bean
		@ConditionalOnMissingBean
		QueryStringBracketsCustomizer queryStringBracketsCustomizer() {
			return new QueryStringBracketsCustomizer();
		}

	}

	/** Only in the microservices that are OAuth 2.0 resource servers. */
	@Configuration(proxyBeanMethods = false)
	@ConditionalOnClass(name = "org.springframework.security.oauth2.core.OAuth2AuthenticationException")
	static class AuthenticationConfiguration {

		@Bean
		@ConditionalOnMissingBean
		AuthenticationExceptionHandler authenticationExceptionHandler(Clock clock) {
			return new AuthenticationExceptionHandler(clock);
		}

	}

	/** Only in the microservices that use Spring's data access exceptions. */
	@Configuration(proxyBeanMethods = false)
	@ConditionalOnClass(name = "org.springframework.dao.DataIntegrityViolationException")
	static class PersistenceConfiguration {

		@Bean
		@ConditionalOnMissingBean
		PersistenceExceptionHandler persistenceExceptionHandler(Clock clock) {
			return new PersistenceExceptionHandler(clock);
		}

	}

}

package com.vromero.portfolio.shared_kernel.infrastructure.security;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication.Type;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtTypeValidator;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Secures the APIs of every servlet microservice that is an OAuth 2.0 resource server and requires the
 * {@code spring} feature of the shared kernel: every endpoint needs a valid access token (JWT), except
 * the health of the service, which the probes of the platform call without one.
 * <p>
 * The microservice configures where the tokens come from and for whom they are, with the properties of
 * Spring Boot: {@code spring.security.oauth2.resourceserver.jwt.issuer-uri}, {@code jwk-set-uri} and
 * {@code audiences}. The tokens must be access tokens (RFC 9068): the header {@code typ} must be
 * {@code at+jwt}, so that an ID token, signed by the same issuer, is not accepted. Failures are
 * answered with the standard error responses (ADR-0046) by {@link ApiAuthenticationEntryPoint}.
 * <p>
 * Runs before the security auto-configurations of Spring Boot, which back off when a
 * {@link SecurityFilterChain} exists. Each bean can be replaced by one of the microservice.
 */
@AutoConfiguration(beforeName = {
		"org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration",
		"org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration",
		"org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration" })
@ConditionalOnWebApplication(type = Type.SERVLET)
@ConditionalOnClass(name = {
		"org.springframework.security.config.annotation.web.builders.HttpSecurity",
		"org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider",
		"org.springframework.web.servlet.HandlerExceptionResolver" })
public class ApiSecurityAutoConfiguration {

	/**
	 * Paths that answer a {@code GET} without an access token: the health of the service and its groups
	 * (ADR-0072). Any other method on them needs one.
	 */
	private static final String[] PUBLIC = { "/actuator/health", "/actuator/health/**" };

	/**
	 * Only access tokens (RFC 9068). Spring Boot adds it to the validators of the tokens, which
	 * otherwise accept only the type {@code JWT}.
	 */
	@Bean
	@ConditionalOnMissingBean
	JwtTypeValidator accessTokenTypeValidator() {
		return new JwtTypeValidator("at+jwt", "application/at+jwt");
	}

	@Bean
	@ConditionalOnMissingBean
	ApiAuthenticationEntryPoint apiAuthenticationEntryPoint(
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
		return new ApiAuthenticationEntryPoint(handlerExceptionResolver);
	}

	/**
	 * Every endpoint needs a valid access token, except {@link #PUBLIC}. The APIs are stateless and
	 * receive no cookies, so they need neither sessions nor CSRF protection.
	 */
	@Bean
	@ConditionalOnMissingBean
	SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, ApiAuthenticationEntryPoint entryPoint) {
		return http
				.authorizeHttpRequests(requests -> requests
						.requestMatchers(HttpMethod.GET, PUBLIC).permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(resourceServer -> resourceServer
						.authenticationEntryPoint(entryPoint)
						.jwt(jwt -> {
						}))
				.exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint))
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}

}

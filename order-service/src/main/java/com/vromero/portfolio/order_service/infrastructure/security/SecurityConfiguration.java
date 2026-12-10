package com.vromero.portfolio.order_service.infrastructure.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Temporary security configuration: every endpoint is open until the API is secured with JWT
 * (Keycloak). Without it, the Spring Security starter answers every request with {@code 401}.
 * <p>
 * The API is stateless and receives no cookies, so it needs neither sessions nor CSRF protection.
 */
@Configuration
public class SecurityConfiguration {

	private static final Logger LOGGER = LoggerFactory.getLogger(SecurityConfiguration.class);

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) {
		LOGGER.warn("Every endpoint is open without authentication: temporary until the API is secured with JWT");
		return http
				.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}

}

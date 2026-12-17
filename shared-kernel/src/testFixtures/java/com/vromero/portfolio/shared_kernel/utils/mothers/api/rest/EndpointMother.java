package com.vromero.portfolio.shared_kernel.utils.mothers.api.rest;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;

/**
 * Creates the {@link Endpoint}s of a service, as Spring MVC publishes them, for tests that check
 * something on every endpoint (such as that none answers without authentication). A new endpoint is
 * included without changing the tests: those of the controllers and those of Actuator, which Spring
 * Boot maps apart.
 */
public final class EndpointMother {

	/** Error page of Spring Boot: not an endpoint of the API. */
	private static final String ERROR_PAGE = "/error";

	private EndpointMother() {
	}

	/**
	 * Every endpoint of the service, one per method and path, sorted by method and path: those of every
	 * request mapping of Spring MVC (controllers and Actuator). A mapping without a method is requested
	 * with {@code GET}.
	 */
	public static List<Endpoint> allOf(ApplicationContext context) {
		return context.getBeansOfType(RequestMappingInfoHandlerMapping.class).values().stream()
				.flatMap(handlerMapping -> handlerMapping.getHandlerMethods().keySet().stream())
				.flatMap(EndpointMother::endpoints)
				.distinct()
				.filter(endpoint -> !endpoint.path().equals(ERROR_PAGE))
				.sorted(Comparator.comparing(Endpoint::toString))
				.toList();
	}

	private static Stream<Endpoint> endpoints(RequestMappingInfo mapping) {
		Set<RequestMethod> methods = mapping.getMethodsCondition().getMethods();
		Set<RequestMethod> requested = methods.isEmpty() ? Set.of(RequestMethod.GET) : methods;
		return mapping.getPathPatternsCondition().getPatternValues().stream()
				.flatMap(path -> requested.stream().map(method -> new Endpoint(method.asHttpMethod(), path)));
	}

}

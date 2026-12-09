package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Base class of the controllers of version 1 of the API: sets {@value #BASE_PATH} as their root
 * path (ADR-0047).
 * <p>
 * Subclasses never declare a class-level {@code @RequestMapping}, which would replace this one: they
 * declare the path of their resource on each handler method (for example,
 * {@code @PostMapping("/orders")}).
 */
@RequestMapping(ApiV1Controller.BASE_PATH)
public abstract class ApiV1Controller {

	public static final String BASE_PATH = "/api/v1";

}

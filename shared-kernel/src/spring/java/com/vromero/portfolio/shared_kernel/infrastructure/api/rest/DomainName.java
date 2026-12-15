package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Maps the public names that the domain gives to a rejected value (ADR-0027) to the JSON path of the
 * body of a request that holds it, when they differ (ADR-0070). It is declared on the record of the
 * body, once per path: {@code @DomainName(origin = "city", target = "shippingAddress.city")}.
 * <p>
 * Paths are written without positions, which are kept when they are translated:
 * {@code origin = "lines.price", target = "lines.unitPrice"} turns {@code lines[1].price.amount}
 * into {@code lines[1].unitPrice.amount}. An origin also maps the names that start with it, and the
 * longest origin wins. A name without a mapping must be a path of the body as it is.
 * <p>
 * The target is unique, but the domain may give the value several names (for example, when the
 * request is converted into several value objects), so the origin is a list of names.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Repeatable(DomainNames.class)
public @interface DomainName {

	/** The names that the domain gives to the value, without positions (for example, {@code "lines.price"}). */
	String[] origin();

	/** The JSON path of the value in the body, without positions (for example, {@code "lines.unitPrice"}). */
	String target();

}

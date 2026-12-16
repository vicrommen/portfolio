package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Maps the public names that the domain gives to a rejected value (ADR-0027) to the name of the
 * request that holds it, when they differ (ADR-0070): a JSON path of the body, or the name of a
 * parameter of the query string, the path or the headers. It is declared where the value of the
 * request is declared, once per target: on the record of the body
 * ({@code @DomainName(origin = "city", target = "shippingAddress.city")}), or on the parameter of the
 * handler that receives it ({@code @DomainName(origin = "criteria.page", target = "page")}). Wherever
 * it is declared, it means the same: the target is a name of the request.
 * <p>
 * Names are written without positions, which are kept when they are translated:
 * {@code origin = "lines.price", target = "lines.unitPrice"} turns {@code lines[1].price.amount}
 * into {@code lines[1].unitPrice.amount}. An origin also maps the names that start with it, and the
 * longest origin wins. A translated name that the request does not have, and a name without a
 * mapping, are returned as the domain gives them.
 * <p>
 * The target is unique, but the domain may give the value several names (for example, when the
 * request is converted into several value objects), so the origin is a list of names.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.TYPE, ElementType.PARAMETER })
@Repeatable(DomainNames.class)
public @interface DomainName {

	/** The names that the domain gives to the value, without positions (for example, {@code "lines.price"}). */
	String[] origin();

	/**
	 * The name of the value in the request, without positions: a JSON path of the body (for example,
	 * {@code "lines.unitPrice"}) or the name of a parameter (for example, {@code "page"}).
	 */
	String target();

}

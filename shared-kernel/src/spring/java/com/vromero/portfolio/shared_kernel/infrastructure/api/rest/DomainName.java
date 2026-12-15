package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Public names that the domain gives to the value received in a field of a request record, when they
 * differ from the name of the field (ADR-0027). It maps the {@code field} of an error, named by the
 * domain, to the JSON path of the request that the client sent (ADR-0046).
 * <p>
 * It maps one segment of a path, not a whole path: {@code @DomainName("price")} on
 * {@code PlaceOrderLineRequest.unitPrice} turns {@code lines[1].price.amount} into
 * {@code lines[1].unitPrice.amount}, wherever the record appears. A field without it has the same
 * name in the domain and in the JSON.
 * <p>
 * The JSON name of the field is unique, but the domain may give the value several names (for
 * example, when the request is converted into several value objects or aggregates), so it takes a
 * list of names. Two fields of the same record must not declare the same name.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.RECORD_COMPONENT, ElementType.FIELD })
public @interface DomainName {

	/** The names that the domain gives to the value of the field. */
	String[] value();

}

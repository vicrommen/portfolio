package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The {@link DomainName} mappings of a record of a body or a parameter, declared by repeating the annotation. */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.TYPE, ElementType.PARAMETER })
public @interface DomainNames {

	DomainName[] value();

}

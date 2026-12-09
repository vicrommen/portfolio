package com.vromero.portfolio.shared_kernel.domain;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.vromero.portfolio.shared_kernel.domain.text.Text;

/**
 * Public name of a value object, used in its error messages instead of the class name (for
 * example, {@code "city"}). Mandatory for value objects validated with {@link Text}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ValueObjectName {

	String value();

}

/**
 * Domain layer of the shared kernel.
 * <p>
 * Contains the domain building blocks shared by every microservice, such as the base class for
 * identifiers. Framework-free: it must not depend on Spring or any other framework.
 * <p>
 * This package holds the base of every value object ({@code Value}, its public name and the shared
 * validations) and the hierarchy of domain exceptions. Each other building block lives in its own
 * subpackage, with the exceptions it raises: {@code aggregate}, {@code id}, {@code text},
 * {@code number}, {@code money}, {@code time}, {@code list} and {@code criteria} (ADR-0015).
 */
package com.vromero.portfolio.shared_kernel.domain;

/**
 * Spring Security configuration shared by the microservices that are OAuth 2.0 resource servers: every
 * endpoint needs a valid access token (JWT), and the failures are answered with the standard error
 * responses of the APIs (ADR-0046).
 */
package com.vromero.portfolio.shared_kernel.infrastructure.security;

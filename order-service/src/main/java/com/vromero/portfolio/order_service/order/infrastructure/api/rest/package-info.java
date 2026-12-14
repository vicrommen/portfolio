/**
 * REST adapter of the order domain (ADR-0047): the responses every endpoint answers, their
 * assemblers and the request parts that several use cases read. Each use case has its own
 * subpackage, with its controller and the requests only it reads (ADR-0068).
 */
package com.vromero.portfolio.order_service.order.infrastructure.api.rest;

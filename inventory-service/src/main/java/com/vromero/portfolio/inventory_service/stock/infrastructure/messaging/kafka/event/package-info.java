/**
 * The events of other services that change the stocks, received from Kafka: the listener of each topic, and
 * what it needs to pass each event to its {@code EventProcessor}. Each version of an event has its own
 * subpackage, with its payload and its processor.
 */
package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event;

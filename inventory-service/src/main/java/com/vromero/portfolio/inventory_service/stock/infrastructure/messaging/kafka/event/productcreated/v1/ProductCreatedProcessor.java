package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.productcreated.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.application.register.RegisterStock;
import com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.Event;
import com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.EventProcessor;

/**
 * Registers the stock of a product when catalog-service creates it.
 */
@Component
class ProductCreatedProcessor implements EventProcessor<ProductCreatedPayload> {

	private final RegisterStock registerStock;

	ProductCreatedProcessor(RegisterStock registerStock) {
		this.registerStock = registerStock;
	}

	@Override
	public String eventName() {
		return "product.created.v1";
	}

	@Override
	public Class<ProductCreatedPayload> payloadType() {
		return ProductCreatedPayload.class;
	}

	@Override
	public void process(Event<ProductCreatedPayload> event) {
		ProductCreatedPayload payload = event.payload();
		registerStock.registerOnEvent(event.id(), payload.productId(), payload.name());
	}

}

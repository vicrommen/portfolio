package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.productupdated.v1;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.inventory_service.stock.application.rename.RenameStockOnProductNameUpdated;
import com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.Event;
import com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event.EventProcessor;

/**
 * Renames the stock of a product when catalog-service updates its name. An update of its other parts changes
 * nothing in the stock.
 */
@Component
class ProductUpdatedProcessor implements EventProcessor<ProductUpdatedPayload> {

	private final RenameStockOnProductNameUpdated renameStockOnProductNameUpdated;

	ProductUpdatedProcessor(RenameStockOnProductNameUpdated renameStockOnProductNameUpdated) {
		this.renameStockOnProductNameUpdated = renameStockOnProductNameUpdated;
	}

	@Override
	public String eventName() {
		return "product.updated.v1";
	}

	@Override
	public Class<ProductUpdatedPayload> payloadType() {
		return ProductUpdatedPayload.class;
	}

	@Override
	public void process(Event<ProductUpdatedPayload> event) {
		ProductUpdatedPayload payload = event.payload();
		payload.newName().ifPresent(
				newName -> renameStockOnProductNameUpdated.rename(event.id(), payload.productId(), newName));
	}

}

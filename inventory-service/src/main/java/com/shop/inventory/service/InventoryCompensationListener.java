package com.shop.inventory.service;

import com.shop.inventory.event.InventoryCompensationEvent;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryCompensationListener {
    private final InventoryService service;
    public InventoryCompensationListener(InventoryService service) { this.service = service; }

    @KafkaListener(topics = "inventoryCompensationTopic", groupId = "inventory-service")
    public void compensate(InventoryCompensationEvent event,
                           @Header(name = "eventId", required = false) String eventId) {
        String deduplicationKey = eventId == null
                ? "inventory-compensation:" + event.reservation().reservationId()
                : eventId;
        service.releaseOnce(deduplicationKey, event.reservation());
    }
}

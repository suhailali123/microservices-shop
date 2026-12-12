package com.shop.inventory.service;

import com.shop.inventory.event.InventoryCompensationEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryCompensationListener {
    private final InventoryService service;
    public InventoryCompensationListener(InventoryService service) { this.service = service; }

    @KafkaListener(topics = "inventory-compensation", groupId = "inventory-service")
    public void compensate(InventoryCompensationEvent event) { service.release(event.reservation()); }
}

package com.shop.notification.service;

import com.shop.notification.event.OrderPlacedEvent;
import com.shop.notification.repository.ProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final ProcessedEventRepository processedEvents;

    public NotificationService(ProcessedEventRepository processedEvents) {
        this.processedEvents = processedEvents;
    }

    @Transactional
    public void handle(String eventId, OrderPlacedEvent event) {
        if (processedEvents.markProcessedIfAbsent(eventId) == 0) return;
        log.info("Order confirmation email queued: order={}, email={}, amount={}",
                event.orderNumber(), event.email(), event.amount());
    }
}

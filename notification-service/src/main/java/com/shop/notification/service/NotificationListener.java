package com.shop.notification.service;

import com.shop.notification.event.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {
    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);

    @KafkaListener(topics = "notificationTopic", groupId = "notification-service")
    public void handle(OrderPlacedEvent event) {
        log.info("Order confirmation email queued: order={}, email={}, amount={}",
                event.orderNumber(), event.email(), event.amount());
    }
}

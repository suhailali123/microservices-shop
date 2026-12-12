package com.shop.notification.service;

import com.shop.notification.event.OrderPlacedEvent;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationListener {
    private final NotificationService notifications;

    public NotificationListener(NotificationService notifications) {
        this.notifications = notifications;
    }

    @KafkaListener(topics = "notificationTopic", groupId = "notification-service")
    public void handle(OrderPlacedEvent event, @Header(name = "eventId", required = false) String eventId) {
        String deduplicationKey = eventId == null
                ? "notification:" + event.orderNumber()
                : eventId;
        notifications.handle(deduplicationKey, event);
    }
}

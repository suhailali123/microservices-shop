package com.shop.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shop.order.event.InventoryCompensationEvent;
import com.shop.order.event.OrderPlacedEvent;
import com.shop.order.model.OutboxEvent;
import com.shop.order.repository.OutboxEventRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "outbox.relay", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelayWorker {
    private static final Logger log = LoggerFactory.getLogger(OutboxRelayWorker.class);
    private final OutboxEventRepository events;
    private final KafkaTemplate<String, Object> kafka;
    private final ObjectMapper objectMapper;

    public OutboxRelayWorker(OutboxEventRepository events, KafkaTemplate<String, Object> kafka,
                             ObjectMapper objectMapper) {
        this.events = events;
        this.kafka = kafka;
        this.objectMapper = objectMapper;
    }

    @Scheduled(initialDelayString = "${outbox.relay.initial-delay:1000}",
            fixedDelayString = "${outbox.relay.delay:1000}")
    @Transactional
    public void relayPendingEvents() {
        for (OutboxEvent event : events.findPendingForUpdate()) {
            try {
                Object payload = deserialize(event);
                ProducerRecord<String, Object> record =
                        new ProducerRecord<>(event.getTopic(), event.getAggregateId(), payload);
                record.headers().add("eventId", event.getEventId().toString().getBytes(StandardCharsets.UTF_8));
                kafka.send(record).get(10, TimeUnit.SECONDS);
                event.markPublished(Instant.now());
            } catch (Exception exception) {
                if (exception instanceof InterruptedException) Thread.currentThread().interrupt();
                event.recordFailure();
                log.error("Failed to publish outbox event {} (attempt {})", event.getEventId(),
                        event.getRetryCount(), exception);
            }
        }
    }

    private Object deserialize(OutboxEvent event) throws Exception {
        return switch (event.getEventType()) {
            case "OrderPlacedEvent" -> objectMapper.readValue(event.getPayload(), OrderPlacedEvent.class);
            case "InventoryCompensationEvent" ->
                    objectMapper.readValue(event.getPayload(), InventoryCompensationEvent.class);
            default -> throw new IllegalArgumentException("Unsupported outbox event type: " + event.getEventType());
        };
    }
}

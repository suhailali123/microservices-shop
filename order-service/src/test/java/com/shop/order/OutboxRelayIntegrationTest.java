package com.shop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shop.order.event.OrderPlacedEvent;
import com.shop.order.model.OutboxEvent;
import com.shop.order.model.OutboxStatus;
import com.shop.order.repository.OutboxEventRepository;
import com.shop.order.service.OutboxRelayWorker;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.support.SendResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = {"outbox.relay.enabled=true", "outbox.relay.initial-delay=3600000",
        "outbox.relay.delay=3600000", "eureka.client.enabled=false"})
class OutboxRelayIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("outbox_test").withUsername("test").withPassword("test");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired OutboxEventRepository events;
    @Autowired OutboxRelayWorker relay;
    @Autowired ObjectMapper objectMapper;
    @MockBean KafkaTemplate<String, Object> kafka;

    @Test
    void marksEventPublishedOnlyAfterKafkaAcknowledges() throws Exception {
        OrderPlacedEvent payload = new OrderPlacedEvent(42L, "buyer@example.com", new BigDecimal("25.00"), "CONFIRMED");
        OutboxEvent event = events.saveAndFlush(new OutboxEvent("Order", "42", "OrderPlacedEvent",
                "notificationTopic", objectMapper.writeValueAsString(payload)));
        doReturn(CompletableFuture.<SendResult<String, Object>>completedFuture(null)).when(kafka)
                .send(org.mockito.ArgumentMatchers.<ProducerRecord<String, Object>>any());

        relay.relayPendingEvents();

        verify(kafka).send(org.mockito.ArgumentMatchers.<ProducerRecord<String, Object>>any());
        OutboxEvent published = events.findById(event.getId()).orElseThrow();
        assertThat(published.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(published.getPublishedAt()).isNotNull();
    }
}

package com.shop.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.shop.order.dto.CreateOrderRequest;
import com.shop.order.dto.InventoryReservationRequest;
import com.shop.order.dto.OrderResponse;
import com.shop.order.repository.OutboxEventRepository;
import com.shop.order.service.OrderFulfillmentClient;
import com.shop.order.service.PaymentResult;
import com.shop.order.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = {"outbox.relay.enabled=false", "eureka.client.enabled=false"})
class OrderSagaIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("order_test").withUsername("test").withPassword("test");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired OrderService orders;
    @Autowired OutboxEventRepository outbox;
    @MockBean OrderFulfillmentClient fulfillment;

    @Test
    void confirmsOrderWhenPaymentCompletes() {
        long outboxCount = outbox.count();
        AtomicInteger availableStock = new AtomicInteger(10);
        doAnswer(invocation -> {
            InventoryReservationRequest request = invocation.getArgument(0);
            availableStock.addAndGet(-request.items().stream().mapToInt(InventoryReservationRequest.Item::quantity).sum());
            return null;
        }).when(fulfillment).reserve(any());
        when(fulfillment.charge(any())).thenAnswer(invocation -> {
            var request = invocation.getArgument(0, com.shop.order.dto.PaymentChargeRequest.class);
            return new PaymentResult(1L, request.orderNumber(), request.amount(), "PAYMENT_COMPLETED", request.idempotencyKey());
        });

        OrderResponse response = orders.place(orderRequest(new BigDecimal("25.00")));

        assertThat(response.status()).isEqualTo(com.shop.order.model.OrderStatus.CONFIRMED);
        assertThat(availableStock).hasValue(9);
        verify(fulfillment).reserve(any(InventoryReservationRequest.class));
        verify(fulfillment, never()).release(any());
        assertThat(outbox.count()).isEqualTo(outboxCount + 1);
    }

    @Test
    void releasesReservedStockWhenPaymentFails() {
        long outboxCount = outbox.count();
        AtomicInteger availableStock = new AtomicInteger(10);
        doAnswer(invocation -> {
            InventoryReservationRequest request = invocation.getArgument(0);
            availableStock.addAndGet(-request.items().stream().mapToInt(InventoryReservationRequest.Item::quantity).sum());
            return null;
        }).when(fulfillment).reserve(any());
        doAnswer(invocation -> {
            InventoryReservationRequest request = invocation.getArgument(0);
            availableStock.addAndGet(request.items().stream().mapToInt(InventoryReservationRequest.Item::quantity).sum());
            return null;
        }).when(fulfillment).release(any());
        when(fulfillment.charge(any())).thenAnswer(invocation -> {
            var request = invocation.getArgument(0, com.shop.order.dto.PaymentChargeRequest.class);
            return new PaymentResult(2L, request.orderNumber(), request.amount(), "PAYMENT_FAILED", request.idempotencyKey());
        });

        OrderResponse response = orders.place(orderRequest(new BigDecimal("150.00")));

        assertThat(response.status()).isEqualTo(com.shop.order.model.OrderStatus.CANCELLED);
        assertThat(availableStock).hasValue(10);
        verify(fulfillment).reserve(any(InventoryReservationRequest.class));
        verify(fulfillment).release(any(InventoryReservationRequest.class));
        assertThat(outbox.count()).isEqualTo(outboxCount);
    }

    private static CreateOrderRequest orderRequest(BigDecimal price) {
        return new CreateOrderRequest("buyer@example.com",
                List.of(new CreateOrderRequest.Item("SKU-1", 1, price)));
    }
}

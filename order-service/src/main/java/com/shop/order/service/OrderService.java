package com.shop.order.service;

import com.shop.order.dto.CreateOrderRequest;
import com.shop.order.dto.InventoryReservationRequest;
import com.shop.order.dto.OrderResponse;
import com.shop.order.dto.PaymentChargeRequest;
import com.shop.order.event.OrderPlacedEvent;
import com.shop.order.event.InventoryCompensationEvent;
import com.shop.order.model.Order;
import com.shop.order.model.OrderLineItem;
import com.shop.order.model.OutboxEvent;
import com.shop.order.model.OrderStatus;
import com.shop.order.repository.OutboxEventRepository;
import com.shop.order.repository.OrderRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final OrderFulfillmentClient fulfillment;
    private final OutboxEventRepository outbox;
    private final ObjectMapper objectMapper;

    public OrderService(OrderRepository orders, OrderFulfillmentClient fulfillment, OutboxEventRepository outbox,
                        ObjectMapper objectMapper) {
        this.orders = orders;
        this.fulfillment = fulfillment;
        this.outbox = outbox;
        this.objectMapper = objectMapper;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public OrderResponse place(CreateOrderRequest request) {
        BigDecimal total = request.items().stream()
                .map(item -> item.price().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Order order = new Order(request.email(), total);
        for (CreateOrderRequest.Item item : request.items()) {
            order.addLineItem(new OrderLineItem(item.skuCode(), item.quantity()));
        }
        order = orders.save(order);

        InventoryReservationRequest reservation = new InventoryReservationRequest(order.getOrderNumber().toString(),
                request.items().stream().map(item -> new InventoryReservationRequest.Item(item.skuCode(), item.quantity())).toList());
        try {
            fulfillment.reserve(reservation);
        } catch (RuntimeException exception) {
            compensate(reservation, exception);
            order.setStatus(OrderStatus.CANCELLED);
            orders.save(order);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Inventory reservation failed", exception);
        }

        PaymentResult result;
        try {
            result = fulfillment.charge(new PaymentChargeRequest(order.getOrderNumber(), total,
                    "order-" + order.getOrderNumber(), request.email()));
        } catch (RuntimeException exception) {
            compensate(reservation, exception);
            order.setStatus(OrderStatus.CANCELLED);
            return response(orders.save(order));
        }
        if (!"PAYMENT_COMPLETED".equals(result.status())) {
            compensate(reservation, null);
            order.setStatus(OrderStatus.CANCELLED);
            return response(orders.save(order));
        }
        order.setStatus(OrderStatus.CONFIRMED);
        order = orders.save(order);
        addOutboxEvent("Order", order.getOrderNumber().toString(), "OrderPlacedEvent", "notificationTopic",
                new OrderPlacedEvent(order.getOrderNumber(), order.getEmail(), order.getTotalAmount(),
                        order.getStatus().name()));
        return response(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse find(Long orderNumber) {
        return orders.findById(orderNumber).map(OrderService::response)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private void compensate(InventoryReservationRequest reservation, RuntimeException paymentFailure) {
        try {
            fulfillment.release(reservation);
        } catch (RuntimeException compensationFailure) {
            addOutboxEvent("Order", reservation.reservationId(), "InventoryCompensationEvent",
                    "inventoryCompensationTopic", new InventoryCompensationEvent(reservation));
            if (paymentFailure != null) compensationFailure.addSuppressed(paymentFailure);
        }
    }

    private void addOutboxEvent(String aggregateType, String aggregateId, String eventType, String topic,
                                Object payload) {
        try {
            outbox.save(new OutboxEvent(aggregateType, aggregateId, eventType, topic,
                    objectMapper.writeValueAsString(payload)));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize outbox event " + eventType, exception);
        }
    }

    private static OrderResponse response(Order order) {
        return new OrderResponse(order.getOrderNumber(), order.getEmail(), order.getTotalAmount(), order.getStatus(),
                order.getLineItems().stream().map(item -> new OrderResponse.LineItem(item.getSkuCode(), item.getQuantity())).toList());
    }
}

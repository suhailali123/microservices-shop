package com.shop.order.service;

import com.shop.order.dto.InventoryReservationRequest;
import com.shop.order.dto.PaymentChargeRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

@Component
public class RestOrderFulfillmentClient implements OrderFulfillmentClient {
    private final RestClient restClient;
    private final String inventoryUrl;
    private final String paymentUrl;

    public RestOrderFulfillmentClient(RestClient.Builder builder,
            @Value("${services.inventory-url}") String inventoryUrl,
            @Value("${services.payment-url}") String paymentUrl) {
        this.restClient = builder.build();
        this.inventoryUrl = inventoryUrl;
        this.paymentUrl = paymentUrl;
    }

    @Override
    @CircuitBreaker(name = "inventory")
    @Retry(name = "inventory")
    public void reserve(InventoryReservationRequest request) {
        restClient.post().uri(inventoryUrl + "/api/inventory/reserve").body(request).retrieve().toBodilessEntity();
    }

    @Override
    @CircuitBreaker(name = "inventory")
    @Retry(name = "inventory")
    public void release(InventoryReservationRequest request) {
        restClient.post().uri(inventoryUrl + "/api/inventory/release").body(request).retrieve().toBodilessEntity();
    }

    @Override
    @CircuitBreaker(name = "payment")
    @Retry(name = "payment")
    public PaymentResult charge(PaymentChargeRequest request) {
        return restClient.post().uri(paymentUrl + "/api/payment").body(request).retrieve().body(PaymentResult.class);
    }
}

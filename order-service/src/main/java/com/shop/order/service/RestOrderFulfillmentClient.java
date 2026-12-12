package com.shop.order.service;

import com.shop.order.dto.InventoryReservationRequest;
import com.shop.order.dto.PaymentChargeRequest;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Component
public class RestOrderFulfillmentClient implements OrderFulfillmentClient {
    private final RestClient restClient;
    private final String inventoryUrl;
    private final String paymentUrl;
    private final TimeLimiterRegistry timeLimiters;
    private final AsyncTaskExecutor executor;

    public RestOrderFulfillmentClient(RestClient.Builder builder,
            @Value("${services.inventory-url}") String inventoryUrl,
            @Value("${services.payment-url}") String paymentUrl,
            TimeLimiterRegistry timeLimiters,
            @Qualifier("applicationTaskExecutor") AsyncTaskExecutor executor) {
        this.restClient = builder.build();
        this.inventoryUrl = inventoryUrl;
        this.paymentUrl = paymentUrl;
        this.timeLimiters = timeLimiters;
        this.executor = executor;
    }

    @Override
    @CircuitBreaker(name = "inventory")
    @Retry(name = "inventory")
    @Bulkhead(name = "inventory", type = Bulkhead.Type.SEMAPHORE)
    public void reserve(InventoryReservationRequest request) {
        execute("inventory", () -> {
            restClient.post().uri(inventoryUrl + "/api/inventory/reserve").body(request).retrieve().toBodilessEntity();
            return null;
        });
    }

    @Override
    @CircuitBreaker(name = "inventory")
    @Retry(name = "inventory")
    @Bulkhead(name = "inventory", type = Bulkhead.Type.SEMAPHORE)
    public void release(InventoryReservationRequest request) {
        execute("inventory", () -> {
            restClient.post().uri(inventoryUrl + "/api/inventory/release").body(request).retrieve().toBodilessEntity();
            return null;
        });
    }

    @Override
    @CircuitBreaker(name = "payment")
    @Retry(name = "payment")
    @Bulkhead(name = "payment", type = Bulkhead.Type.SEMAPHORE)
    public PaymentResult charge(PaymentChargeRequest request) {
        return execute("payment", () ->
                restClient.post().uri(paymentUrl + "/api/payment").body(request).retrieve().body(PaymentResult.class));
    }

    private <T> T execute(String name, Supplier<T> operation) {
        CompletableFuture<T> task = CompletableFuture.supplyAsync(operation, executor);
        try {
            return timeLimiters.timeLimiter(name).executeFutureSupplier(() -> task);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            task.cancel(true);
            throw new IllegalStateException("Interrupted while calling " + name + " service", exception);
        } catch (Exception exception) {
            task.cancel(true);
            throw new IllegalStateException("Call to " + name + " service failed or timed out", exception);
        }
    }
}

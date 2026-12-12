package com.shop.order.service;

import com.shop.order.dto.InventoryReservationRequest;
import com.shop.order.dto.PaymentChargeRequest;

public interface OrderFulfillmentClient {
    void reserve(InventoryReservationRequest request);
    void release(InventoryReservationRequest request);
    PaymentResult charge(PaymentChargeRequest request);
}

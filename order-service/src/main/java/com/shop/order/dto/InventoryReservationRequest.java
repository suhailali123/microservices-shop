package com.shop.order.dto;

import java.util.List;

public record InventoryReservationRequest(String reservationId, List<Item> items) {
    public record Item(String skuCode, int quantity) {}
}

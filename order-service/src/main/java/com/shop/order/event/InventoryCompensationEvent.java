package com.shop.order.event;

import com.shop.order.dto.InventoryReservationRequest;

public record InventoryCompensationEvent(InventoryReservationRequest reservation) {}

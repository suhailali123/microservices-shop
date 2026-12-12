package com.shop.inventory.event;

import com.shop.inventory.dto.InventoryRequest;

public record InventoryCompensationEvent(InventoryRequest reservation) {}

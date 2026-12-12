package com.shop.inventory.dto;

public record InventoryResponse(String skuCode, int availableQuantity, boolean inStock) {}

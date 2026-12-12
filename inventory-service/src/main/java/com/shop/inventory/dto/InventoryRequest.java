package com.shop.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record InventoryRequest(@NotBlank String reservationId, @NotEmpty List<@Valid LineItem> items) {
    public record LineItem(@NotBlank String skuCode, @Positive int quantity) {}
}

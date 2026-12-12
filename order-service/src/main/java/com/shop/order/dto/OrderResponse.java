package com.shop.order.dto;

import com.shop.order.model.OrderStatus;
import java.math.BigDecimal;
import java.util.List;

public record OrderResponse(Long orderNumber, String email, BigDecimal totalAmount, OrderStatus status,
                            List<LineItem> lineItems) {
    public record LineItem(String skuCode, int quantity) {}
}

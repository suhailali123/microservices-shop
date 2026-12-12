package com.shop.order.dto;

import java.math.BigDecimal;

public record PaymentChargeRequest(Long orderNumber, BigDecimal amount, String idempotencyKey, String email) {}

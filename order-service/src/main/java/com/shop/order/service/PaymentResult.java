package com.shop.order.service;

import java.math.BigDecimal;

public record PaymentResult(Long paymentId, Long orderNumber, BigDecimal amount, String status, String idempotencyKey) {}

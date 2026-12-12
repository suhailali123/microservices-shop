package com.shop.payment.dto;

import java.math.BigDecimal;

public record PaymentResponse(Long paymentId, Long orderNumber, BigDecimal amount, String status, String idempotencyKey) {}

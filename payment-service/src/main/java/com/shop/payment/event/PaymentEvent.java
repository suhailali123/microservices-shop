package com.shop.payment.event;

import java.math.BigDecimal;

public record PaymentEvent(Long paymentId, Long orderNumber, BigDecimal amount, String status, String idempotencyKey) {}

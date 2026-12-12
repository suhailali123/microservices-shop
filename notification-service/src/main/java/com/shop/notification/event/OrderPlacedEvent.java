package com.shop.notification.event;

import java.math.BigDecimal;

public record OrderPlacedEvent(Long orderNumber, String email, BigDecimal amount, String status) {}

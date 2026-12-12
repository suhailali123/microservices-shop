package com.shop.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record PaymentRequest(@NotNull Long orderNumber, @NotNull @Positive BigDecimal amount,
                             @NotBlank String idempotencyKey, @NotBlank String email) {}

package com.shop.payment.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "payments", uniqueConstraints = @UniqueConstraint(columnNames = "idempotency_key"))
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;
    @Column(nullable = false)
    private Long orderNumber;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private String status;
    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    protected Payment() {}
    public Payment(Long orderNumber, BigDecimal amount, String status, String idempotencyKey) {
        this.orderNumber = orderNumber; this.amount = amount; this.status = status; this.idempotencyKey = idempotencyKey;
    }
    public Long getPaymentId() { return paymentId; }
    public Long getOrderNumber() { return orderNumber; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
    public String getIdempotencyKey() { return idempotencyKey; }
}

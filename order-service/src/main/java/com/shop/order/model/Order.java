package com.shop.order.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderNumber;
    @Column(nullable = false)
    private String email;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLineItem> lineItems = new ArrayList<>();

    protected Order() {}
    public Order(String email, BigDecimal totalAmount) {
        this.email = email; this.totalAmount = totalAmount; this.status = OrderStatus.PENDING;
    }
    public void addLineItem(OrderLineItem lineItem) { lineItems.add(lineItem); lineItem.setOrder(this); }
    public void setStatus(OrderStatus status) { this.status = status; }
    public Long getOrderNumber() { return orderNumber; }
    public String getEmail() { return email; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public OrderStatus getStatus() { return status; }
    public List<OrderLineItem> getLineItems() { return List.copyOf(lineItems); }
}

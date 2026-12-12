package com.shop.order.model;

import jakarta.persistence.*;

@Entity
@Table(name = "order_line_items")
public class OrderLineItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_number", nullable = false)
    private Order order;
    @Column(nullable = false)
    private String skuCode;
    @Column(nullable = false)
    private int quantity;

    protected OrderLineItem() {}
    public OrderLineItem(String skuCode, int quantity) { this.skuCode = skuCode; this.quantity = quantity; }
    void setOrder(Order order) { this.order = order; }
    public String getSkuCode() { return skuCode; }
    public int getQuantity() { return quantity; }
}

package com.shop.inventory.model;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory", uniqueConstraints = @UniqueConstraint(columnNames = "sku_code"))
public class Inventory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sku_code", nullable = false, unique = true)
    private String skuCode;
    @Column(nullable = false)
    private int quantity;

    protected Inventory() {}
    public Inventory(String skuCode, int quantity) { this.skuCode = skuCode; this.quantity = quantity; }
    public Long getId() { return id; }
    public String getSkuCode() { return skuCode; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}

package com.shop.inventory.model;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory_reservations")
public class Reservation {
    @Id
    private String reservationId;
    @Column(nullable = false)
    private boolean released;

    protected Reservation() {}
    public Reservation(String reservationId) { this.reservationId = reservationId; }
    public boolean isReleased() { return released; }
    public void release() { this.released = true; }
}

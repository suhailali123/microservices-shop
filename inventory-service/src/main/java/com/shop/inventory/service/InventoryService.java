package com.shop.inventory.service;

import com.shop.inventory.dto.InventoryRequest;
import com.shop.inventory.dto.InventoryResponse;
import com.shop.inventory.model.Inventory;
import com.shop.inventory.model.Reservation;
import com.shop.inventory.repository.ProcessedEventRepository;
import com.shop.inventory.repository.InventoryRepository;
import com.shop.inventory.repository.ReservationRepository;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {
    private final InventoryRepository inventory;
    private final ReservationRepository reservations;
    private final ProcessedEventRepository processedEvents;

    public InventoryService(InventoryRepository inventory, ReservationRepository reservations,
                             ProcessedEventRepository processedEvents) {
        this.inventory = inventory;
        this.reservations = reservations;
        this.processedEvents = processedEvents;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "inventory", key = "#skuCode")
    public InventoryResponse checkSku(String skuCode) {
        return inventory.findBySkuCode(skuCode)
                .map(item -> new InventoryResponse(skuCode, item.getQuantity(), item.getQuantity() > 0))
                .orElse(new InventoryResponse(skuCode, 0, false));
    }

    @Transactional
    @CacheEvict(value = "inventory", allEntries = true)
    public void reserve(InventoryRequest request) {
        if (reservations.existsById(request.reservationId())) return;
        Map<String, Integer> requested = aggregate(request);
        Map<Inventory, Integer> locked = new TreeMap<>((left, right) -> left.getSkuCode().compareTo(right.getSkuCode()));
        for (Map.Entry<String, Integer> line : requested.entrySet()) {
            Inventory item = inventory.findLockedBySkuCode(line.getKey())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Unknown SKU: " + line.getKey()));
            locked.put(item, line.getValue());
        }
        for (Map.Entry<Inventory, Integer> line : locked.entrySet()) {
            if (line.getKey().getQuantity() < line.getValue()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient inventory for " + line.getKey().getSkuCode());
            }
        }
        locked.forEach((item, quantity) -> item.setQuantity(item.getQuantity() - quantity));
        reservations.save(new Reservation(request.reservationId()));
    }

    @Transactional
    @CacheEvict(value = "inventory", allEntries = true)
    public void release(InventoryRequest request) {
        Reservation reservation = reservations.findById(request.reservationId()).orElse(null);
        if (reservation == null || reservation.isReleased()) return;
        for (Map.Entry<String, Integer> line : aggregate(request).entrySet()) {
            Inventory item = inventory.findLockedBySkuCode(line.getKey())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Unknown SKU: " + line.getKey()));
            item.setQuantity(item.getQuantity() + line.getValue());
        }
        reservation.release();
    }

    @Transactional
    @CacheEvict(value = "inventory", allEntries = true)
    public void releaseOnce(String eventId, InventoryRequest request) {
        if (processedEvents.markProcessedIfAbsent(eventId) == 0) return;
        release(request);
    }

    private static Map<String, Integer> aggregate(InventoryRequest request) {
        Map<String, Integer> quantities = new TreeMap<>();
        request.items().forEach(item -> quantities.merge(item.skuCode(), item.quantity(), Integer::sum));
        return quantities;
    }

    @Transactional
    @CacheEvict(value = "inventory", allEntries = true)
    public Inventory createOrUpdate(String skuCode, int quantity) {
        if (quantity < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity cannot be negative");
        Inventory item = inventory.findBySkuCode(skuCode).orElseGet(() -> new Inventory(skuCode, quantity));
        item.setQuantity(quantity);
        return inventory.save(item);
    }
}

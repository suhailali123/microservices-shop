package com.shop.inventory.controller;

import com.shop.inventory.dto.InventoryRequest;
import com.shop.inventory.dto.InventoryResponse;
import com.shop.inventory.model.Inventory;
import com.shop.inventory.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService service;
    public InventoryController(InventoryService service) { this.service = service; }

    @GetMapping("/check")
    public List<InventoryResponse> check(@RequestParam List<String> skuCode) {
        return skuCode.stream().map(service::checkSku).toList();
    }
    @PostMapping("/reserve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reserve(@Valid @RequestBody InventoryRequest request) { service.reserve(request); }
    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@Valid @RequestBody InventoryRequest request) { service.release(request); }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Inventory upsert(@Valid @RequestBody StockRequest request) {
        return service.createOrUpdate(request.skuCode(), request.quantity());
    }

    public record StockRequest(@NotBlank String skuCode, @PositiveOrZero int quantity) {}
}

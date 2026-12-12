package com.shop.product.controller;

import com.shop.product.model.Product;
import com.shop.product.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/product")
public class ProductController {
    private final ProductService products;
    public ProductController(ProductService products) { this.products = products; }

    @GetMapping
    public List<Product> findAll() { return products.findAll(); }
    @GetMapping("/{id}")
    public Product findById(@PathVariable String id) { return products.findById(id); }
    @GetMapping("/sku/{skuCode}")
    public Product findBySkuCode(@PathVariable String skuCode) { return products.findBySkuCode(skuCode); }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody ProductRequest request) {
        return products.create(new Product(null, request.name(), request.description(), request.skuCode(), request.price()));
    }
    @PutMapping("/{id}")
    public Product update(@PathVariable String id, @Valid @RequestBody ProductRequest request) {
        return products.update(id, new Product(id, request.name(), request.description(), request.skuCode(), request.price()));
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) { products.delete(id); }

    public record ProductRequest(@NotBlank String name, String description, @NotBlank String skuCode,
                                 @NotNull @Positive BigDecimal price) {}
}

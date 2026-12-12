package com.shop.product.service;

import com.shop.product.model.Product;
import com.shop.product.repository.ProductRepository;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {
    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Cacheable("catalog")
    public List<Product> findAll() {
        return products.findAll();
    }

    @Cacheable(value = "productById", key = "#id")
    public Product findById(String id) {
        return products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    @Cacheable(value = "products", key = "#skuCode")
    public Product findBySkuCode(String skuCode) {
        return products.findBySkuCode(skuCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    @CacheEvict(value = {"products", "productById", "catalog"}, allEntries = true)
    public Product create(Product product) {
        return products.save(product);
    }

    @CacheEvict(value = {"products", "productById", "catalog"}, allEntries = true)
    public Product update(String id, Product product) {
        if (!products.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        product.setId(id);
        return products.save(product);
    }

    @CacheEvict(value = {"products", "productById", "catalog"}, allEntries = true)
    public void delete(String id) {
        if (!products.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        products.deleteById(id);
    }
}

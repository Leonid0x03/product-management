package com.example.product.product.dto;

import com.example.product.product.Product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        String unit,
        CategoryRef category,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public record CategoryRef(Long id, String name) {}

    public static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(), p.getSku(), p.getName(), p.getDescription(),
                p.getPrice(), p.getUnit(),
                new CategoryRef(p.getCategory().getId(), p.getCategory().getName()),
                p.isActive(), p.getCreatedAt(), p.getUpdatedAt());
    }
}

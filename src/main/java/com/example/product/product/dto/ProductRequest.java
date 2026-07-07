package com.example.product.product.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 64) String sku,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String description,
        @NotNull @PositiveOrZero BigDecimal price,
        @NotBlank @Size(max = 32) String unit,
        @NotNull Long categoryId,
        Boolean active
) {}

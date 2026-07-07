package com.example.product.product;

import com.example.product.common.GlobalExceptionHandler;
import com.example.product.common.PageResponse;
import com.example.product.common.exception.NotFoundException;
import com.example.product.product.dto.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    @Autowired MockMvc mvc;
    @MockBean ProductService service;

    private ProductResponse sample() {
        return new ProductResponse(1L, "SKU-1", "Milk", null,
                new BigDecimal("2.50"), "bottle",
                new ProductResponse.CategoryRef(5L, "Dairy"),
                true, Instant.now(), Instant.now());
    }

    @Test
    void list_returnsPageEnvelope() throws Exception {
        when(service.search(eq("milk"), eq(5L), any()))
                .thenReturn(new PageResponse<>(List.of(sample()), 0, 20, 1, 1));

        mvc.perform(get("/api/v1/products?search=milk&categoryId=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.data[0].sku").value("SKU-1"))
                .andExpect(jsonPath("$.data[0].category.name").value("Dairy"));
    }

    @Test
    void create_returns201() throws Exception {
        when(service.create(any())).thenReturn(sample());

        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-1\",\"name\":\"Milk\",\"price\":2.50,\"unit\":\"bottle\",\"categoryId\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_negativePrice_returns400() throws Exception {
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-1\",\"name\":\"Milk\",\"price\":-1,\"unit\":\"bottle\",\"categoryId\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[?(@.field=='price')]").exists());
    }

    @Test
    void create_overPrecisePrice_returns400() throws Exception {
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-1\",\"name\":\"Milk\",\"price\":1.999,\"unit\":\"bottle\",\"categoryId\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[?(@.field=='price')]").exists());
    }

    @Test
    void getById_missing_returns404() throws Exception {
        when(service.getById(9L)).thenThrow(new NotFoundException("Product not found: 9"));

        mvc.perform(get("/api/v1/products/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}

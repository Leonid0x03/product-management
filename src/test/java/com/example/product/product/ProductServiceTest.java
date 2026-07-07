package com.example.product.product;

import com.example.product.category.Category;
import com.example.product.category.CategoryService;
import com.example.product.common.PageResponse;
import com.example.product.common.exception.ConflictException;
import com.example.product.common.exception.NotFoundException;
import com.example.product.product.dto.ProductRequest;
import com.example.product.product.dto.ProductResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ProductServiceTest {

    ProductRepository repository;
    CategoryService categoryService;
    ProductService service;
    Category dairy;

    @BeforeEach
    void setUp() {
        repository = mock(ProductRepository.class);
        categoryService = mock(CategoryService.class);
        service = new ProductService(repository, categoryService);
        dairy = new Category("Dairy");
    }

    private ProductRequest request() {
        return new ProductRequest("SKU-1", "Milk", null,
                new BigDecimal("2.50"), "bottle", 5L, null);
    }

    @Test
    void create_persistsWithCategory() {
        when(repository.existsBySku("SKU-1")).thenReturn(false);
        when(categoryService.getEntity(5L)).thenReturn(dairy);
        when(repository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse result = service.create(request());

        assertThat(result.sku()).isEqualTo("SKU-1");
        assertThat(result.category().name()).isEqualTo("Dairy");
        assertThat(result.active()).isTrue(); // defaults to true when null
    }

    @Test
    void create_duplicateSku_throwsConflict() {
        when(repository.existsBySku("SKU-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void create_missingCategory_throwsNotFound() {
        when(repository.existsBySku("SKU-1")).thenReturn(false);
        when(categoryService.getEntity(5L)).thenThrow(new NotFoundException("Category not found: 5"));

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void search_wrapsPageResponse() {
        Product p = new Product("SKU-1", "Milk", null,
                new BigDecimal("2.50"), "bottle", dairy, true);
        Page<Product> page = new PageImpl<>(List.of(p), PageRequest.of(0, 20), 1);
        when(repository.search(eq("milk"), eq(5L), any())).thenReturn(page);

        PageResponse<ProductResponse> result =
                service.search("milk", 5L, PageRequest.of(0, 20));

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.data()).hasSize(1);
        assertThat(result.data().get(0).sku()).isEqualTo("SKU-1");
    }

    @Test
    void getById_missing_throwsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(1L)).isInstanceOf(NotFoundException.class);
    }
}

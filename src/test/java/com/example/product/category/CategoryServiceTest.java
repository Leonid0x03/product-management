package com.example.product.category;

import com.example.product.category.dto.CategoryRequest;
import com.example.product.category.dto.CategoryResponse;
import com.example.product.common.exception.ConflictException;
import com.example.product.common.exception.NotFoundException;
import com.example.product.product.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CategoryServiceTest {

    CategoryRepository repository;
    ProductRepository productRepository;
    CategoryService service;

    @BeforeEach
    void setUp() {
        repository = mock(CategoryRepository.class);
        productRepository = mock(ProductRepository.class);
        service = new CategoryService(repository, productRepository);
    }

    @Test
    void create_persistsAndReturnsResponse() {
        when(repository.existsByName("Dairy")).thenReturn(false);
        when(repository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoryResponse result = service.create(new CategoryRequest("Dairy"));

        assertThat(result.name()).isEqualTo("Dairy");
        verify(repository).save(any(Category.class));
    }

    @Test
    void create_duplicateName_throwsConflict() {
        when(repository.existsByName("Dairy")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CategoryRequest("Dairy")))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void getById_missing_throwsNotFound() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(1L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void delete_missing_throwsNotFound() {
        when(repository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(NotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    @Test
    void delete_existing_noProducts_deletes() {
        when(repository.existsById(1L)).thenReturn(true);
        when(productRepository.existsByCategoryId(1L)).thenReturn(false);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void delete_hasProducts_throwsConflict() {
        when(repository.existsById(1L)).thenReturn(true);
        when(productRepository.existsByCategoryId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).deleteById(any());
    }
}

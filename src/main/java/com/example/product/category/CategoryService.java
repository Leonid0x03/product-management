package com.example.product.category;

import com.example.product.category.dto.CategoryRequest;
import com.example.product.category.dto.CategoryResponse;
import com.example.product.common.exception.ConflictException;
import com.example.product.common.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CategoryService {

    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) {
        this.repository = repository;
    }

    public CategoryResponse create(CategoryRequest request) {
        if (repository.existsByName(request.name())) {
            throw new ConflictException("Category name already exists: " + request.name());
        }
        Category saved = repository.save(new Category(request.name()));
        return CategoryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAll() {
        return repository.findAll().stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getById(Long id) {
        return CategoryResponse.from(getEntity(id));
    }

    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = getEntity(id);
        if (repository.existsByNameAndIdNot(request.name(), id)) {
            throw new ConflictException("Category name already exists: " + request.name());
        }
        category.setName(request.name());
        return CategoryResponse.from(repository.save(category));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Category not found: " + id);
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Category getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found: " + id));
    }
}

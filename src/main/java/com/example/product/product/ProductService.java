package com.example.product.product;

import com.example.product.category.Category;
import com.example.product.category.CategoryService;
import com.example.product.common.PageResponse;
import com.example.product.common.exception.ConflictException;
import com.example.product.common.exception.NotFoundException;
import com.example.product.product.dto.ProductRequest;
import com.example.product.product.dto.ProductResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

    private final ProductRepository repository;
    private final CategoryService categoryService;

    public ProductService(ProductRepository repository, CategoryService categoryService) {
        this.repository = repository;
        this.categoryService = categoryService;
    }

    public ProductResponse create(ProductRequest request) {
        if (repository.existsBySku(request.sku())) {
            throw new ConflictException("SKU already exists: " + request.sku());
        }
        Category category = categoryService.getEntity(request.categoryId());
        Product product = new Product(
                request.sku(), request.name(), request.description(),
                request.price(), request.unit(), category,
                request.active() == null ? true : request.active());
        return ProductResponse.from(repository.save(product));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String search, Long categoryId, Pageable pageable) {
        return PageResponse.from(
                repository.search(search, categoryId, pageable).map(ProductResponse::from));
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        return ProductResponse.from(getEntity(id));
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getEntity(id);
        if (repository.existsBySkuAndIdNot(request.sku(), id)) {
            throw new ConflictException("SKU already exists: " + request.sku());
        }
        Category category = categoryService.getEntity(request.categoryId());
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setUnit(request.unit());
        product.setCategory(category);
        if (request.active() != null) {
            product.setActive(request.active());
        }
        return ProductResponse.from(repository.save(product));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Product not found: " + id);
        }
        repository.deleteById(id);
    }

    private Product getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }
}

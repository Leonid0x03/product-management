package com.example.product.product;

import com.example.product.category.Category;
import com.example.product.category.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositoryTest {

    @Autowired ProductRepository products;
    @Autowired CategoryRepository categories;

    Category dairy;
    Category drinks;

    @BeforeEach
    void seed() {
        products.deleteAll();
        categories.deleteAll();
        dairy = categories.save(new Category("Dairy"));
        drinks = categories.save(new Category("Drinks"));
        products.save(new Product("SKU-MILK", "Fresh Milk", null,
                new BigDecimal("2.50"), "bottle", dairy, true));
        products.save(new Product("SKU-COLA", "Cola Drink", null,
                new BigDecimal("1.20"), "can", drinks, true));
    }

    @Test
    void search_byName_caseInsensitive() {
        Page<Product> page = products.search("milk", null, PageRequest.of(0, 10));
        assertThat(page.getContent()).extracting(Product::getSku).containsExactly("SKU-MILK");
    }

    @Test
    void search_bySku() {
        Page<Product> page = products.search("SKU-COLA", null, PageRequest.of(0, 10));
        assertThat(page.getContent()).extracting(Product::getSku).containsExactly("SKU-COLA");
    }

    @Test
    void search_filterByCategory() {
        Page<Product> page = products.search(null, drinks.getId(), PageRequest.of(0, 10));
        assertThat(page.getContent()).extracting(Product::getSku).containsExactly("SKU-COLA");
    }

    @Test
    void search_noFilters_returnsAll() {
        Page<Product> page = products.search(null, null, PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void existsBySku_trueForSeeded_falseForMissing() {
        assertThat(products.existsBySku("SKU-MILK")).isTrue();
        assertThat(products.existsBySku("SKU-MISSING")).isFalse();
    }

    @Test
    void existsBySkuAndIdNot_falseForSameId_trueForDifferentId() {
        Product milk = products.search("milk", null, PageRequest.of(0, 10))
                .getContent().get(0);

        assertThat(products.existsBySkuAndIdNot("SKU-MILK", milk.getId())).isFalse();
        assertThat(products.existsBySkuAndIdNot("SKU-MILK", milk.getId() + 1000)).isTrue();
    }
}

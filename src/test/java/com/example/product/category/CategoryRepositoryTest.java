package com.example.product.category;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CategoryRepositoryTest {

    @Autowired
    CategoryRepository repository;

    @Test
    void existsByName_and_timestampsPopulated() {
        Category saved = repository.save(new Category("Beverages"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(repository.existsByName("Beverages")).isTrue();
        assertThat(repository.existsByNameAndIdNot("Beverages", saved.getId())).isFalse();
        assertThat(repository.existsByNameAndIdNot("Beverages", 999L)).isTrue();
    }
}

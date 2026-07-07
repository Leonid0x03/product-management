package com.example.product.category;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Test
    void save_duplicateName_throwsDataIntegrityViolation() {
        repository.saveAndFlush(new Category("Snacks"));

        assertThatThrownBy(() -> repository.saveAndFlush(new Category("Snacks")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}

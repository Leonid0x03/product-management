package com.example.product.common;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PageResponseTest {

    @Test
    void from_mapsPageMetadata() {
        Page<String> page = new PageImpl<>(
                List.of("a", "b"), PageRequest.of(1, 2), 10);

        PageResponse<String> result = PageResponse.from(page);

        assertThat(result.data()).containsExactly("a", "b");
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(10);
        assertThat(result.totalPages()).isEqualTo(5);
    }
}

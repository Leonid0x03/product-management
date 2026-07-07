package com.example.product;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductApiIntegrationTest {

    @Autowired MockMvc mvc;

    @Test
    void fullFlow_createCategory_createProduct_searchIt() throws Exception {
        // create category -> capture id
        String categoryJson = mvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Beverages\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long categoryId = com.jayway.jsonpath.JsonPath.parse(categoryJson).read("$.id",
                Integer.class).longValue();

        // create product in that category
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-COLA\",\"name\":\"Cola\",\"price\":1.20,"
                                + "\"unit\":\"can\",\"categoryId\":" + categoryId + "}"))
                .andExpect(status().isCreated());

        // duplicate SKU -> 409
        mvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-COLA\",\"name\":\"Cola 2\",\"price\":1.30,"
                                + "\"unit\":\"can\",\"categoryId\":" + categoryId + "}"))
                .andExpect(status().isConflict());

        // search finds it
        mvc.perform(get("/api/v1/products?search=cola&categoryId=" + categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.data[0].sku").value("SKU-COLA"));

        // category still has a product -> delete is rejected with 409
        mvc.perform(delete("/api/v1/categories/" + categoryId))
                .andExpect(status().isConflict());
    }
}

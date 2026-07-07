# Product Management Module Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a supermarket product-management REST API (Category + Product CRUD with search/filter/pagination) using Spring Boot + JPA on PostgreSQL.

**Architecture:** Layered Spring Boot app — `Controller → Service → Repository (Spring Data JPA) → Entity`. DTOs isolate the API contract from entities. A global `@RestControllerAdvice` produces a uniform error envelope. PostgreSQL runs via Docker Compose; Hibernate `ddl-auto=update` creates tables in dev.

**Tech Stack:** Java 21, Spring Boot 3.3.5, Spring Data JPA, Jakarta Bean Validation, PostgreSQL 16, springdoc-openapi 2.6.0, Maven, JUnit 5, Testcontainers.

## Global Constraints

- Java 21, Spring Boot 3.3.5, Maven build.
- Base path for all endpoints: `/api/v1`.
- Package root: `com.example.product`.
- All request/response bodies use DTOs — never expose JPA entities directly.
- Money field `price`: `BigDecimal`, column `NUMERIC(12,2)`, must be `>= 0`.
- Error envelope (every error response): `{ timestamp, status, error, message, details? }`.
- `ddl-auto=update` is for dev only (documented tech-debt; not production).
- TDD: write the failing test first for every behavior. Commit after each green task.

---

## File Structure

```
ProductManagement/
├── docker-compose.yml
├── pom.xml
├── src/main/resources/application.yml
├── src/main/java/com/example/product/
│   ├── ProductManagementApplication.java
│   ├── common/
│   │   ├── ApiError.java                 # error envelope record
│   │   ├── GlobalExceptionHandler.java   # @RestControllerAdvice
│   │   ├── PageResponse.java             # generic paginated list envelope
│   │   └── exception/
│   │       ├── NotFoundException.java
│   │       └── ConflictException.java
│   ├── category/
│   │   ├── Category.java                 # entity
│   │   ├── CategoryRepository.java
│   │   ├── CategoryService.java
│   │   ├── CategoryController.java
│   │   └── dto/{CategoryRequest, CategoryResponse}.java
│   └── product/
│       ├── Product.java                  # entity
│       ├── ProductRepository.java
│       ├── ProductService.java
│       ├── ProductController.java
│       └── dto/{ProductRequest, ProductResponse}.java
└── src/test/java/com/example/product/... # mirrors main
```

---

## Task 1: Project scaffolding + Postgres + smoke test

**Files:**
- Create: `pom.xml`
- Create: `docker-compose.yml`
- Create: `src/main/resources/application.yml`
- Create: `src/main/java/com/example/product/ProductManagementApplication.java`
- Test: `src/test/java/com/example/product/ProductManagementApplicationTests.java`
- Test resource: `src/test/resources/application.yml`

**Interfaces:**
- Consumes: nothing (first task).
- Produces: runnable Spring Boot context under package `com.example.product`; Postgres reachable at `localhost:5432`, db `productdb`, user/pass `product`/`product`.

- [ ] **Step 1: Write `pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.5</version>
        <relativePath/>
    </parent>

    <groupId>com.example</groupId>
    <artifactId>product-management</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>product-management</name>

    <properties>
        <java.version>21</java.version>
        <testcontainers.version>1.20.3</testcontainers.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
            <version>2.6.0</version>
        </dependency>

        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>postgresql</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.testcontainers</groupId>
                <artifactId>testcontainers-bom</artifactId>
                <version>${testcontainers.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Write `docker-compose.yml`**

```yaml
services:
  postgres:
    image: postgres:16
    container_name: product-postgres
    environment:
      POSTGRES_DB: productdb
      POSTGRES_USER: product
      POSTGRES_PASSWORD: product
    ports:
      - "5432:5432"
    volumes:
      - product-pgdata:/var/lib/postgresql/data

volumes:
  product-pgdata:
```

- [ ] **Step 3: Write `src/main/resources/application.yml`**

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/productdb
    username: product
    password: product
  jpa:
    hibernate:
      ddl-auto: update
    properties:
      hibernate:
        format_sql: true
    open-in-view: false
server:
  port: 8080
springdoc:
  swagger-ui:
    path: /swagger-ui.html
```

- [ ] **Step 4: Write the application class**

```java
package com.example.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ProductManagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProductManagementApplication.class, args);
    }
}
```

- [ ] **Step 5: Write the failing smoke test (context loads on Testcontainers Postgres)**

`src/test/java/com/example/product/ProductManagementApplicationTests.java`:
```java
package com.example.product;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers
class ProductManagementApplicationTests {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void contextLoads() {
    }
}
```

- [ ] **Step 6: Run the test to verify it fails first, then passes after wiring**

Run: `./mvnw test -Dtest=ProductManagementApplicationTests`
Expected: PASS (context loads; Testcontainers pulls postgres:16 — requires Docker running).

- [ ] **Step 7: Commit**

```bash
git add pom.xml docker-compose.yml src/main/resources/application.yml src/main/java src/test/java
git commit -m "chore: scaffold Spring Boot app with Postgres + smoke test"
```

---

## Task 2: Common error/pagination primitives

**Files:**
- Create: `src/main/java/com/example/product/common/exception/NotFoundException.java`
- Create: `src/main/java/com/example/product/common/exception/ConflictException.java`
- Create: `src/main/java/com/example/product/common/ApiError.java`
- Create: `src/main/java/com/example/product/common/PageResponse.java`

**Interfaces:**
- Consumes: nothing.
- Produces:
  - `NotFoundException(String message)` — thrown by services when an id is missing.
  - `ConflictException(String message)` — thrown on duplicate/constraint conflicts.
  - `ApiError` record: `ApiError(Instant timestamp, int status, String error, String message, List<ApiError.FieldError> details)` + nested `record FieldError(String field, String message)`.
  - `PageResponse<T>` record: `PageResponse(List<T> data, int page, int size, long totalElements, int totalPages)` + static `PageResponse<T> from(org.springframework.data.domain.Page<T> page)`.

- [ ] **Step 1: Write exceptions (no test — trivial value types, covered by service tests)**

`NotFoundException.java`:
```java
package com.example.product.common.exception;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
```

`ConflictException.java`:
```java
package com.example.product.common.exception;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
```

- [ ] **Step 2: Write `ApiError.java`**

```java
package com.example.product.common;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        List<FieldError> details
) {
    public record FieldError(String field, String message) {}
}
```

- [ ] **Step 3: Write the failing test for `PageResponse.from`**

`src/test/java/com/example/product/common/PageResponseTest.java`:
```java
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
```

- [ ] **Step 4: Run test to verify it fails**

Run: `./mvnw test -Dtest=PageResponseTest`
Expected: FAIL — `PageResponse` does not exist / does not compile.

- [ ] **Step 5: Write `PageResponse.java`**

```java
package com.example.product.common;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(
        List<T> data,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
```

- [ ] **Step 6: Run test to verify it passes**

Run: `./mvnw test -Dtest=PageResponseTest`
Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/example/product/common src/test/java/com/example/product/common
git commit -m "feat: add common error and pagination primitives"
```

---

## Task 3: Category entity + repository

**Files:**
- Create: `src/main/java/com/example/product/category/Category.java`
- Create: `src/main/java/com/example/product/category/CategoryRepository.java`
- Test: `src/test/java/com/example/product/category/CategoryRepositoryTest.java`

**Interfaces:**
- Consumes: nothing from prior tasks.
- Produces:
  - `Category` entity with getters/setters: `Long getId()`, `String getName()/setName(String)`, `Instant getCreatedAt()`, `Instant getUpdatedAt()`.
  - `CategoryRepository extends JpaRepository<Category, Long>` with:
    - `boolean existsByName(String name)`
    - `boolean existsByNameAndIdNot(String name, Long id)`

- [ ] **Step 1: Write the `Category` entity**

```java
package com.example.product.category;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "categories",
        uniqueConstraints = @UniqueConstraint(name = "uk_category_name", columnNames = "name"))
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Category() {}

    public Category(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
```

- [ ] **Step 2: Write the repository**

```java
package com.example.product.category;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, Long id);
}
```

- [ ] **Step 3: Write the failing repository test**

`CategoryRepositoryTest.java`:
```java
package com.example.product.category;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class CategoryRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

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
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./mvnw test -Dtest=CategoryRepositoryTest`
Expected: PASS (entity maps, unique/derived queries work).

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/product/category src/test/java/com/example/product/category
git commit -m "feat: add Category entity and repository"
```

---

## Task 4: Category DTOs + service

**Files:**
- Create: `src/main/java/com/example/product/category/dto/CategoryRequest.java`
- Create: `src/main/java/com/example/product/category/dto/CategoryResponse.java`
- Create: `src/main/java/com/example/product/category/CategoryService.java`
- Test: `src/test/java/com/example/product/category/CategoryServiceTest.java`

**Interfaces:**
- Consumes: `CategoryRepository`, `NotFoundException`, `ConflictException`.
- Produces:
  - `CategoryRequest(@NotBlank String name)`.
  - `CategoryResponse(Long id, String name, Instant createdAt, Instant updatedAt)` + static `from(Category)`.
  - `CategoryService` methods: `CategoryResponse create(CategoryRequest)`, `List<CategoryResponse> getAll()`, `CategoryResponse getById(Long)`, `CategoryResponse update(Long, CategoryRequest)`, `void delete(Long)`, plus `Category getEntity(Long)` (used later by ProductService).

- [ ] **Step 1: Write the DTOs**

`CategoryRequest.java`:
```java
package com.example.product.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 120) String name
) {}
```

`CategoryResponse.java`:
```java
package com.example.product.category.dto;

import com.example.product.category.Category;

import java.time.Instant;

public record CategoryResponse(
        Long id,
        String name,
        Instant createdAt,
        Instant updatedAt
) {
    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
```

- [ ] **Step 2: Write the failing service test**

`CategoryServiceTest.java`:
```java
package com.example.product.category;

import com.example.product.category.dto.CategoryRequest;
import com.example.product.category.dto.CategoryResponse;
import com.example.product.common.exception.ConflictException;
import com.example.product.common.exception.NotFoundException;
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
    CategoryService service;

    @BeforeEach
    void setUp() {
        repository = mock(CategoryRepository.class);
        service = new CategoryService(repository);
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
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./mvnw test -Dtest=CategoryServiceTest`
Expected: FAIL — `CategoryService` does not exist.

- [ ] **Step 4: Write `CategoryService`**

```java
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
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./mvnw test -Dtest=CategoryServiceTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/example/product/category src/test/java/com/example/product/category
git commit -m "feat: add Category DTOs and service"
```

---

## Task 5: Global exception handler + Category controller

**Files:**
- Create: `src/main/java/com/example/product/common/GlobalExceptionHandler.java`
- Create: `src/main/java/com/example/product/category/CategoryController.java`
- Test: `src/test/java/com/example/product/category/CategoryControllerTest.java`

**Interfaces:**
- Consumes: `CategoryService`, `ApiError`, `NotFoundException`, `ConflictException`.
- Produces:
  - `GlobalExceptionHandler` mapping: `MethodArgumentNotValidException → 400`, `NotFoundException → 404`, `ConflictException → 409`, `DataIntegrityViolationException → 409`.
  - `CategoryController` at `/api/v1/categories`: `GET` (200 list), `POST` (201), `GET /{id}` (200), `PUT /{id}` (200), `DELETE /{id}` (204).

- [ ] **Step 1: Write `GlobalExceptionHandler`**

```java
package com.example.product.common;

import com.example.product.common.exception.ConflictException;
import com.example.product.common.exception.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        List<ApiError.FieldError> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ApiError.FieldError(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Validation failed", details);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), null);
    }

    @ExceptionHandler({ConflictException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ApiError> handleConflict(RuntimeException ex) {
        return build(HttpStatus.CONFLICT, "Conflict: " + ex.getMessage(), null);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String message,
                                           List<ApiError.FieldError> details) {
        ApiError body = new ApiError(
                Instant.now(), status.value(), status.getReasonPhrase(), message, details);
        return ResponseEntity.status(status).body(body);
    }
}
```

- [ ] **Step 2: Write the failing controller test**

`CategoryControllerTest.java`:
```java
package com.example.product.category;

import com.example.product.category.dto.CategoryResponse;
import com.example.product.common.GlobalExceptionHandler;
import com.example.product.common.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CategoryController.class)
@Import(GlobalExceptionHandler.class)
class CategoryControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    CategoryService service;

    @Test
    void create_returns201() throws Exception {
        when(service.create(any())).thenReturn(
                new CategoryResponse(1L, "Dairy", Instant.now(), Instant.now()));

        mvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dairy\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Dairy"));
    }

    @Test
    void create_blankName_returns400() throws Exception {
        mvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details[0].field").value("name"));
    }

    @Test
    void create_duplicate_returns409() throws Exception {
        when(service.create(any())).thenThrow(new ConflictException("dup"));

        mvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dairy\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void delete_returns204() throws Exception {
        mvc.perform(delete("/api/v1/categories/1"))
                .andExpect(status().isNoContent());
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./mvnw test -Dtest=CategoryControllerTest`
Expected: FAIL — `CategoryController` does not exist.

- [ ] **Step 4: Write `CategoryController`**

```java
package com.example.product.category;

import com.example.product.category.dto.CategoryRequest;
import com.example.product.category.dto.CategoryResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @GetMapping
    public List<CategoryResponse> getAll() {
        return service.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public CategoryResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable Long id,
                                   @Valid @RequestBody CategoryRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./mvnw test -Dtest=CategoryControllerTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/example/product/common src/main/java/com/example/product/category src/test/java/com/example/product/category
git commit -m "feat: add global exception handler and Category controller"
```

---

## Task 6: Product entity + repository (with search/filter query)

**Files:**
- Create: `src/main/java/com/example/product/product/Product.java`
- Create: `src/main/java/com/example/product/product/ProductRepository.java`
- Test: `src/test/java/com/example/product/product/ProductRepositoryTest.java`

**Interfaces:**
- Consumes: `Category` entity.
- Produces:
  - `Product` entity with getters/setters for: `id, sku, name, description, price, unit, category, active, createdAt, updatedAt`. Constructor `Product(String sku, String name, String description, BigDecimal price, String unit, Category category, boolean active)`.
  - `ProductRepository extends JpaRepository<Product, Long>` with:
    - `boolean existsBySku(String sku)`
    - `boolean existsBySkuAndIdNot(String sku, Long id)`
    - `Page<Product> search(String search, Long categoryId, Pageable pageable)` — `search` matches name OR sku (case-insensitive LIKE), both params nullable.

- [ ] **Step 1: Write the `Product` entity**

```java
package com.example.product.product;

import com.example.product.category.Category;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products",
        uniqueConstraints = @UniqueConstraint(name = "uk_product_sku", columnNames = "sku"))
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String sku;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private String unit;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected Product() {}

    public Product(String sku, String name, String description, BigDecimal price,
                   String unit, Category category, boolean active) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.price = price;
        this.unit = unit;
        this.category = category;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
```

- [ ] **Step 2: Write the repository with the search query**

```java
package com.example.product.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);
    boolean existsBySkuAndIdNot(String sku, Long id);

    @Query("""
            SELECT p FROM Product p
            WHERE (:search IS NULL
                   OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.sku)  LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
            """)
    Page<Product> search(@Param("search") String search,
                         @Param("categoryId") Long categoryId,
                         Pageable pageable);
}
```

- [ ] **Step 3: Write the failing repository test**

`ProductRepositoryTest.java`:
```java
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ProductRepositoryTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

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
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./mvnw test -Dtest=ProductRepositoryTest`
Expected: PASS (all four search scenarios).

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/product/product src/test/java/com/example/product/product
git commit -m "feat: add Product entity and repository with search"
```

---

## Task 7: Product DTOs + service

**Files:**
- Create: `src/main/java/com/example/product/product/dto/ProductRequest.java`
- Create: `src/main/java/com/example/product/product/dto/ProductResponse.java`
- Create: `src/main/java/com/example/product/product/ProductService.java`
- Test: `src/test/java/com/example/product/product/ProductServiceTest.java`

**Interfaces:**
- Consumes: `ProductRepository`, `CategoryService.getEntity(Long)`, `PageResponse`, `NotFoundException`, `ConflictException`.
- Produces:
  - `ProductRequest(@NotBlank String sku, @NotBlank String name, String description, @NotNull @PositiveOrZero BigDecimal price, @NotBlank String unit, @NotNull Long categoryId, Boolean active)`.
  - `ProductResponse(Long id, String sku, String name, String description, BigDecimal price, String unit, CategoryRef category, boolean active, Instant createdAt, Instant updatedAt)` with nested `record CategoryRef(Long id, String name)` + static `from(Product)`.
  - `ProductService`: `ProductResponse create(ProductRequest)`, `PageResponse<ProductResponse> search(String, Long, Pageable)`, `ProductResponse getById(Long)`, `ProductResponse update(Long, ProductRequest)`, `void delete(Long)`.

- [ ] **Step 1: Write the DTOs**

`ProductRequest.java`:
```java
package com.example.product.product.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 64) String sku,
        @NotBlank @Size(max = 200) String name,
        @Size(max = 2000) String description,
        @NotNull @PositiveOrZero BigDecimal price,
        @NotBlank @Size(max = 32) String unit,
        @NotNull Long categoryId,
        Boolean active
) {}
```

`ProductResponse.java`:
```java
package com.example.product.product.dto;

import com.example.product.product.Product;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        String unit,
        CategoryRef category,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public record CategoryRef(Long id, String name) {}

    public static ProductResponse from(Product p) {
        return new ProductResponse(
                p.getId(), p.getSku(), p.getName(), p.getDescription(),
                p.getPrice(), p.getUnit(),
                new CategoryRef(p.getCategory().getId(), p.getCategory().getName()),
                p.isActive(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
```

- [ ] **Step 2: Write the failing service test**

`ProductServiceTest.java`:
```java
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
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./mvnw test -Dtest=ProductServiceTest`
Expected: FAIL — `ProductService` does not exist.

- [ ] **Step 4: Write `ProductService`**

```java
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
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./mvnw test -Dtest=ProductServiceTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/example/product/product src/test/java/com/example/product/product
git commit -m "feat: add Product DTOs and service"
```

---

## Task 8: Product controller

**Files:**
- Create: `src/main/java/com/example/product/product/ProductController.java`
- Test: `src/test/java/com/example/product/product/ProductControllerTest.java`

**Interfaces:**
- Consumes: `ProductService`, `GlobalExceptionHandler`, `PageResponse`.
- Produces: `ProductController` at `/api/v1/products`: `GET` (200, params `search`, `categoryId`, `page`, `size`, `sort` via `Pageable`, default size 20), `POST` (201), `GET /{id}` (200), `PUT /{id}` (200), `DELETE /{id}` (204).

- [ ] **Step 1: Write the failing controller test**

`ProductControllerTest.java`:
```java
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
    void getById_missing_returns404() throws Exception {
        when(service.getById(9L)).thenThrow(new NotFoundException("Product not found: 9"));

        mvc.perform(get("/api/v1/products/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./mvnw test -Dtest=ProductControllerTest`
Expected: FAIL — `ProductController` does not exist.

- [ ] **Step 3: Write `ProductController`**

```java
package com.example.product.product;

import com.example.product.common.PageResponse;
import com.example.product.product.dto.ProductRequest;
import com.example.product.product.dto.ProductResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ProductResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @PageableDefault(size = 20) Pageable pageable) {
        return service.search(search, categoryId, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id,
                                  @Valid @RequestBody ProductRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./mvnw test -Dtest=ProductControllerTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/example/product/product src/test/java/com/example/product/product
git commit -m "feat: add Product controller with search/pagination"
```

---

## Task 9: End-to-end integration test + README

**Files:**
- Test: `src/test/java/com/example/product/ProductApiIntegrationTest.java`
- Create: `README.md`

**Interfaces:**
- Consumes: the full running application (all controllers/services/repositories).
- Produces: a passing end-to-end proof and run instructions.

- [ ] **Step 1: Write the failing end-to-end integration test**

`ProductApiIntegrationTest.java`:
```java
package com.example.product;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ProductApiIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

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
    }
}
```

- [ ] **Step 2: Run test to verify it passes**

Run: `./mvnw test -Dtest=ProductApiIntegrationTest`
Expected: PASS (full CRUD + search on real Postgres).

- [ ] **Step 3: Write `README.md`**

````markdown
# Product Management (Spring Boot)

Supermarket product-management REST API — Category + Product CRUD with search,
filtering, and pagination.

## Stack
Java 21 · Spring Boot 3.3.5 · Spring Data JPA · PostgreSQL 16 · springdoc-openapi

## Run locally
```bash
docker compose up -d          # start PostgreSQL
./mvnw spring-boot:run        # start API on http://localhost:8080
```
Swagger UI: http://localhost:8080/swagger-ui.html

## Test
```bash
./mvnw test                   # requires Docker (Testcontainers)
```

## API (base `/api/v1`)
- `GET/POST /categories`, `GET/PUT/DELETE /categories/{id}`
- `GET /products?search=&categoryId=&page=&size=&sort=`
- `POST /products`, `GET/PUT/DELETE /products/{id}`

> Note: uses Hibernate `ddl-auto=update` for dev convenience. Switch to Flyway
> migrations before any production use.
````

- [ ] **Step 4: Run the full suite**

Run: `./mvnw test`
Expected: PASS — all tests green.

- [ ] **Step 5: Commit**

```bash
git add src/test/java/com/example/product/ProductApiIntegrationTest.java README.md
git commit -m "test: add end-to-end integration test and README"
```

---

## Self-Review

**Spec coverage:**
- Category CRUD → Tasks 3, 4, 5 ✓
- Product CRUD → Tasks 6, 7, 8 ✓
- Search / filter / pagination → Task 6 (repo query), 7 (service), 8 (controller param) ✓
- Uniform error envelope (400/404/409) → Task 2 (`ApiError`), Task 5 (`GlobalExceptionHandler`) ✓
- DTOs isolate entities → Tasks 4, 7 ✓
- PostgreSQL via Docker Compose → Task 1 ✓
- `ddl-auto=update` dev-only, documented → Task 1 (`application.yml`), Task 9 (README note) ✓
- springdoc/Swagger UI default → Task 1 (dependency + config) ✓
- TDD + frequent commits → every task ✓

**Placeholder scan:** No TBD/TODO/"handle edge cases"; all code shown in full. ✓

**Type consistency:**
- `CategoryService.getEntity(Long)` produced in Task 4, consumed in Task 7 ✓
- `PageResponse.from(Page<T>)` defined Task 2, used Task 7 ✓
- `ProductResponse.CategoryRef` defined Task 7, asserted Task 8 ✓
- `ProductRepository.search(String, Long, Pageable)` defined Task 6, used Task 7 ✓
- Error envelope fields (`status`, `details[].field`) consistent across Tasks 2, 5, 8 ✓

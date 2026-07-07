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
./mvnw test                   # runs against in-memory H2 (no Docker needed)
```

## API (base `/api/v1`)
- `GET/POST /categories`, `GET/PUT/DELETE /categories/{id}`
- `GET /products?search=&categoryId=&page=&size=&sort=`
- `POST /products`, `GET/PUT/DELETE /products/{id}`

> Note: uses Hibernate `ddl-auto=update` for dev convenience. Switch to Flyway
> migrations before any production use.

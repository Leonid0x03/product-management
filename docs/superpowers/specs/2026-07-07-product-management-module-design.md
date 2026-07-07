# Thiết kế: Module Quản lý Mặt hàng (Supermarket Product Management)

- **Ngày:** 2026-07-07
- **Trạng thái:** Đã duyệt (chờ review spec)
- **Stack:** Java 21, Spring Boot 3.3+, Spring Data JPA, PostgreSQL, Maven

## 1. Mục tiêu & Phạm vi

Xây dựng một module quản lý mặt hàng cho siêu thị bằng Spring Boot + JPA, phục vụ mục
đích học tập/thực hành đúng cách làm một REST API phân lớp.

**Trong phạm vi:**
- CRUD **Danh mục (Category)**
- CRUD **Mặt hàng (Product)**, mỗi mặt hàng thuộc một danh mục
- **Tìm kiếm / lọc / phân trang** danh sách mặt hàng

**Ngoài phạm vi (YAGNI):**
- Tồn kho / nhập-xuất kho (stock/inventory)
- Danh mục phân cấp cha-con (category để phẳng)
- Xác thực/phân quyền (auth) — có thể bổ sung sau
- Node.js/Prisma (đã loại bỏ khỏi thiết kế; chỉ còn một stack Java)

## 2. Quyết định kiến trúc

| Hạng mục | Quyết định | Lý do |
|---|---|---|
| Stack | Chỉ Java (Spring Boot + JPA) | Người dùng chốt dùng một stack |
| Database | PostgreSQL, chạy qua Docker Compose | Dễ setup nhất quán |
| Quản lý schema | JPA `ddl-auto=update` (dev) | Tiện cho demo. **Không dùng cho production** — production nên chuyển sang Flyway |
| Build | Maven | Phổ biến, dễ theo tài liệu |
| Tài liệu API | springdoc-openapi (Swagger UI) — **có mặc định** | Xem/thử API trực quan tại `/swagger-ui.html` |

## 3. Mô hình dữ liệu

Hai entity, quan hệ **Category 1 — N Product**.

### Category
| Trường | Kiểu | Ràng buộc |
|---|---|---|
| id | Long | PK, identity |
| name | String | **unique**, not null |
| createdAt | Instant | audit, set khi tạo |
| updatedAt | Instant | audit, set khi cập nhật |

### Product
| Trường | Kiểu | Ràng buộc |
|---|---|---|
| id | Long | PK, identity |
| sku | String | **unique**, not null |
| name | String | not null |
| description | String | nullable |
| price | BigDecimal | `NUMERIC(12,2)`, ≥ 0 |
| unit | String | not null (vd: "cái", "kg", "thùng") |
| category | Category | FK `category_id`, not null |
| active | boolean | not null, default `true` |
| createdAt | Instant | audit |
| updatedAt | Instant | audit |

Audit fields dùng `@CreationTimestamp` / `@UpdateTimestamp` (Hibernate).

## 4. REST API

Base path: `/api/v1`. Content-Type: `application/json`. Dùng **DTO** cho request/response,
không lộ entity ra ngoài.

### Category
| Method | Path | Mô tả | Thành công |
|---|---|---|---|
| GET | `/categories` | Danh sách danh mục | 200 |
| POST | `/categories` | Tạo danh mục | 201 |
| GET | `/categories/{id}` | Chi tiết | 200 |
| PUT | `/categories/{id}` | Cập nhật | 200 |
| DELETE | `/categories/{id}` | Xoá | 204 |

`CategoryRequest`: `{ name }`
`CategoryResponse`: `{ id, name, createdAt, updatedAt }`

Xoá danh mục còn mặt hàng tham chiếu → `409 Conflict` (không xoá cascade).

### Product
| Method | Path | Mô tả | Thành công |
|---|---|---|---|
| GET | `/products` | Danh sách (tìm kiếm/lọc/phân trang) | 200 |
| POST | `/products` | Tạo mặt hàng | 201 |
| GET | `/products/{id}` | Chi tiết | 200 |
| PUT | `/products/{id}` | Cập nhật | 200 |
| DELETE | `/products/{id}` | Xoá | 204 |

**Query params cho `GET /products`:**
- `search` — tìm gần đúng theo `name` HOẶC `sku` (LIKE, không phân biệt hoa/thường)
- `categoryId` — lọc theo danh mục
- `page` (mặc định 0), `size` (mặc định 20), `sort` (vd `name,asc`) — Spring `Pageable`

`ProductRequest`: `{ sku, name, description?, price, unit, categoryId, active? }`
`ProductResponse`: `{ id, sku, name, description, price, unit, category: {id, name}, active, createdAt, updatedAt }`

**Response danh sách phân trang (dùng chung cho list):**
```json
{
  "data": [ ... ],
  "page": 0,
  "size": 20,
  "totalElements": 137,
  "totalPages": 7
}
```
Resource đơn (`GET /{id}`) trả object trực tiếp.

## 5. Xử lý lỗi

Global handler bằng `@RestControllerAdvice`. Envelope thống nhất:

```json
{
  "timestamp": "2026-07-07T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Dữ liệu không hợp lệ",
  "details": [ { "field": "price", "message": "phải >= 0" } ]
}
```

| Tình huống | HTTP |
|---|---|
| Validation thất bại (Jakarta Bean Validation) | 400 |
| Không tìm thấy id | 404 |
| Trùng `sku` (product) hoặc `name` (category) | 409 |
| Xoá category còn product tham chiếu | 409 |

Validation dùng `@NotBlank`, `@NotNull`, `@PositiveOrZero`, `@Size`... trên DTO.

## 6. Phân lớp & Cấu trúc dự án

Luồng: `Controller → Service → Repository (Spring Data JPA) → Entity`. Mỗi lớp một
trách nhiệm, test được độc lập.

```
ProductManagement/
├── docker-compose.yml              # Postgres 16
├── pom.xml
├── src/main/resources/
│   └── application.yml              # datasource, jpa ddl-auto=update
├── src/main/java/com/example/product/
│   ├── ProductManagementApplication.java
│   ├── category/
│   │   ├── CategoryController.java
│   │   ├── CategoryService.java
│   │   ├── CategoryRepository.java
│   │   ├── Category.java           # entity
│   │   └── dto/ {CategoryRequest, CategoryResponse}
│   ├── product/
│   │   ├── ProductController.java
│   │   ├── ProductService.java
│   │   ├── ProductRepository.java  # + query search/filter
│   │   ├── Product.java            # entity
│   │   └── dto/ {ProductRequest, ProductResponse, PageResponse}
│   └── common/
│       ├── GlobalExceptionHandler.java
│       ├── ApiError.java
│       └── exception/ {NotFoundException, ConflictException}
└── src/test/java/...               # xem mục 7
```

## 7. Chiến lược kiểm thử (TDD)

Viết test trước, theo từng lớp:

- **Repository** — `@DataJpaTest`: kiểm tra query tìm kiếm (`search` theo name/sku),
  lọc theo `categoryId`, phân trang/sắp xếp.
- **Controller** — `@WebMvcTest` + `MockMvc`: validation (400), mã lỗi (404/409),
  ánh xạ DTO, mã trạng thái thành công.
- **Integration** — `@SpringBootTest`: chạy end-to-end các luồng CRUD + tìm kiếm.

> **Ghi chú hạ tầng test:** Máy dev hiện không có Docker, nên test chạy trên **H2
> in-memory (chế độ tương thích PostgreSQL)** thay vì Testcontainers. App khi chạy
> thật vẫn dùng PostgreSQL. Có thể chuyển test sang Testcontainers khi có Docker.

## 8. Hạ tầng chạy local

`docker-compose.yml` khởi chạy PostgreSQL 16 (biến môi trường DB, volume dữ liệu).
Ứng dụng đọc datasource từ `application.yml`. Thứ tự: `docker compose up -d` →
`./mvnw spring-boot:run`. Hibernate `ddl-auto=update` tự tạo/cập nhật bảng lúc khởi động.

## 9. Rủi ro & Ghi chú

- `ddl-auto=update` không kiểm soát được thay đổi schema và có thể gây lệch dữ liệu khi
  entity đổi — chấp nhận được cho demo học tập, nhưng **phải thay bằng Flyway** nếu lên thật.
- `search` dùng `LIKE` có thể chậm khi dữ liệu lớn — đủ tốt cho demo; nếu cần có thể thêm
  index hoặc full-text sau.
- Chưa có auth: API mở hoàn toàn — chỉ dùng ở môi trường local.

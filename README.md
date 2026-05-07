# Ecommerce Order Service

A production-quality backend service built with **Java 17**, **Spring Boot 3.2**, and **H2** (in-memory relational database).

[![CI](https://github.com/<your-username>/order-service/actions/workflows/ci.yml/badge.svg)](https://github.com/<your-username>/order-service/actions/workflows/ci.yml)

---

## Prerequisites

| Tool | Version |
|------|---------|
| Java | 17+ |
| Maven | 3.9+ |
| Docker | 24+ *(optional)* |

---

## Local Setup & Run

```bash
# Navigate to project root
cd order-service

# Run with Maven wrapper (downloads Maven automatically if needed)
mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run          # macOS / Linux
```

Or with a system-level Maven + JDK 17 on PATH:
```bash
mvn spring-boot:run
```

The service starts on **http://localhost:8080**.

| Resource | URL |
|----------|-----|
| API base | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI spec | http://localhost:8080/api-docs |
| H2 console | http://localhost:8080/h2-console |

> H2 JDBC URL: `jdbc:h2:mem:orderdb` | User: `sa` | Password: *(empty)*

---

## Run with Docker

```bash
# Build image and start container
docker compose up --build

# Stop
docker compose down
```

---

## Run Tests

```bash
mvnw.cmd test       # Windows
./mvnw test         # macOS / Linux
# or
mvn test
```

Expected output: **Tests run: 14, Failures: 0, Errors: 0**

---

## Authentication

Write endpoints require HTTP Basic authentication.

| Credential | Value |
|-----------|-------|
| Username | `admin` |
| Password | `secret` |

**Protected endpoints** (require `Authorization: Basic ...` header):
- `POST /api/products`
- `POST /api/orders`
- `POST /api/orders/{id}/cancel`

**Public endpoints** (no auth needed):
- All `GET` requests
- Swagger UI / OpenAPI spec

---

## API Reference

### Products

#### Create product *(requires auth)*
```bash
curl -u admin:secret -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Gaming Mouse","description":"High-DPI optical mouse","price":59.99,"stockQuantity":25}'
```

#### Get product
```bash
curl http://localhost:8080/api/products/1
```

#### List products — paginated, filterable, sortable
```bash
curl "http://localhost:8080/api/products?name=keyboard&page=0&size=10&sortBy=price&direction=asc"
```

| Param | Default | Notes |
|-------|---------|-------|
| `name` | — | Case-insensitive contains filter |
| `page` | `0` | Zero-based page index |
| `size` | `20` | Items per page |
| `sortBy` | `id` | Any product field: `name`, `price`, `stockQuantity` |
| `direction` | `asc` | `asc` or `desc` |

---

### Orders

#### Place order *(requires auth)*
```bash
curl -u admin:secret -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"items":[{"productId":1,"quantity":2},{"productId":3,"quantity":1}]}'
```

#### Get order
```bash
curl http://localhost:8080/api/orders/1
```

#### Cancel order *(requires auth)*
```bash
curl -u admin:secret -X POST http://localhost:8080/api/orders/1/cancel
```

---

### Reporting

#### Top-selling products
```bash
curl "http://localhost:8080/api/reports/top-selling?startDate=2026-01-01&endDate=2026-12-31&limit=5"
```

| Param | Required | Notes |
|-------|----------|-------|
| `startDate` | yes | ISO date `YYYY-MM-DD`, inclusive |
| `endDate` | yes | ISO date `YYYY-MM-DD`, end-of-day inclusive |
| `limit` | no (default `10`) | Max products returned |

---

## Error Response Shape

```json
{
  "timestamp": "2026-05-07T10:30:00",
  "status": 422,
  "error": "Unprocessable Entity",
  "message": "Insufficient stock for product 'Wireless Headphones' (requested: 5, available: 2)",
  "details": null
}
```

| HTTP Status | Scenario |
|-------------|----------|
| 400 | Validation failure (details array populated) |
| 401 | Missing or invalid credentials on a write endpoint |
| 404 | Product or order not found |
| 409 | Duplicate cancellation |
| 422 | Insufficient stock |
| 500 | Unexpected server error |

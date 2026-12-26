# FixTrack: Project Document

**Project:** FixTrack — Smart Warranty & Repair Management System  
**Course:** Object-Oriented Programming (OOPS) / Java Mini Project  
**Team:** Darshan Ankalagi (`1WA25CS063`), Hruthya C V (`1WA25CS097`), Hemanth Nagesh (`1WA25CS095`), Hemanth G (`1WA25CS094`)

---

## 1. Abstract
FixTrack is a full-stack web application built with Java 17, Spring Boot, PostgreSQL, and React 18 that helps individuals organize their purchased products, track warranty validity, store digital purchase receipts, record repair history with status tracking, and analyze total purchase vs. repair expenditure. All API endpoints are protected with stateless JWT authentication, user-scoped ownership queries, and Bean Validation, while core Java and OOP principles (inheritance, abstraction, polymorphism, generics, collections, streams, Date/Time API, custom exceptions, synchronization, and multithreading) are cleanly demonstrated across the codebase.

## 2. Problem Statement
Consumers frequently buy electronics, home appliances, and gadgets, yet lose track of warranty coverage once paper bills are misplaced or damaged. Without a centralized record:
1. Warranty expiry dates are forgotten, causing missed free repairs or replacements.
2. Paper receipts fade or get lost when claiming service.
3. Repair visits and cumulative repair costs are not tracked over time.
4. Owners cannot easily tell whether a product's repair cost has exceeded a sensible share of its purchase price (e.g., 50% or more).

## 3. Objectives
- Provide secure user registration and login with BCrypt password hashing and stateless JWT tokens.
- Allow users to register products with category enums, purchase date, price, and warranty duration in months/years.
- Compute warranty expiry dates (`LocalDate.plusMonths`) and live warranty status (`ACTIVE`, `EXPIRING_SOON`, `EXPIRED`) on every read so status never goes stale.
- Store PDF/PNG/JPG receipts safely on local disk using UUID filenames with path-traversal checks and PostgreSQL metadata.
- Log repairs with lifecycle status (`REPORTED`, `IN_PROGRESS`, `COMPLETED`) and flag products whose repair cost reaches 50% or more of the purchase price.
- Provide dashboard analytics, stream-based filtering/sorting, asynchronous expense report generation, and parallel reminder processing.

## 4. Functional Requirements
1. **Authentication & Security-Question Recovery:** Register (`POST /api/auth/register`) with unique email, strong password (`@ValidPassword`: 8+ chars, 1 uppercase, 1 lowercase, 1 number, 1 special char), and a `SecurityQuestion` + BCrypt-hashed security answer. Login (`POST /api/auth/login`) returns a 24-hour HS256 JWT. Forgot-password loads the registered email's security question (`POST /api/auth/forgot-password/question`), requires verifying the security answer (`POST /api/auth/forgot-password/verify`) to issue a one-time `resetToken`, and only then allows resetting the password (`POST /api/auth/reset-password`). Logged-in users can also change passwords via `POST /api/auth/change-password` by verifying their current password.
2. **Product, Warranty & AI Receipt Auto-Fill:** Create, list (filtered by `status` and `category`, sorted by `newest`, `purchaseDate`, `price`, or `repairCost`), view, update, and delete products. When adding a product, users can upload a PDF/PNG/JPG receipt (`POST /api/products/extract-receipt`) to auto-extract product name, category, brand, model, purchase date, price, and warranty duration (using Gemini AI when `GEMINI_API_KEY` is set, or offline Apache PDFBox + Windows OCR + `ReceiptTextParser` fallback); any unreadable fields are highlighted for manual entry. Every lookup checks both `id` and authenticated owner `email`.
3. **Repair Tracking:** Add repairs (date cannot be before purchase date or in the future; cost ≥ 0), update repair status (`REPORTED`, `IN_PROGRESS`, `COMPLETED`), and delete repairs.
4. **Receipt Storage:** Upload PDF/PNG/JPG receipts up to 10 MB, view/download inline with `Authorization: Bearer <JWT>`, and delete receipts (plus automatic file cleanup when a product is deleted).
5. **Analytics, Reports & Reminders:** Dashboard summary counts, total purchase/repair spend, category breakdown, unique brands, recent activity log, async `StringBuilder` expense report generation (`GET /api/reports/expenses`, `GET /api/reports/{id}`), and parallel reminder processing (`POST /api/reminders/run`).

*Scope rule:* FixTrack tracks warranty data entered by the user; it does not query or verify external manufacturer warranty APIs or send paid emails.

## 5. Non-Functional Requirements
- **Security:** Stateless Spring Security filter chain, BCrypt password hashing, custom JSON `401` entry point (never `403` for missing/invalid tokens), strict owner-scoped DB queries returning `404` for other users' IDs, and environment-variable-backed secrets/credentials.
- **Reliability & Validation:** Uniform `ApiResponse<T>` JSON envelope across success and error responses via `@RestControllerAdvice`; `@Transactional` boundaries with `spring.jpa.open-in-view=false`; file size limit (10 MB → `413`) and MIME whitelist (`400`).
- **Maintainability:** Layered architecture (Controller → Service interface → Service implementation → Repository → PostgreSQL) with constructor injection and zero Lombok magic.

## 6. Proposed Solution & System Architecture

```mermaid
flowchart LR
  U[User / Browser] --> R[React 18 SPA<br/>Vite + React Router]
  R -- "REST JSON / Multipart<br/>Authorization: Bearer JWT" --> F[JwtFilter<br/>Spring Security]
  F --> C[Controllers<br/>ApiResponse&lt;T&gt;]
  C --> SI[Service Interfaces]
  SI --> S[Service Implementations<br/>Business Logic & @Transactional]
  S --> P[Spring Data JPA Repositories]
  P --> J[JDBC / HikariCP]
  J --> DB[(PostgreSQL<br/>fixtrack)]
  S --> FS[(Local uploads/ folder)]
  S --> AS[ThreadPoolTaskExecutor<br/>Async Reports & Parallel Reminders]
```

## 7. Database Schema & Relationships

```mermaid
erDiagram
  USERS ||--o{ PRODUCTS : owns
  PRODUCTS ||--o| WARRANTIES : has
  PRODUCTS ||--o{ REPAIRS : has
  PRODUCTS ||--o{ RECEIPTS : has
  USERS {
    bigint id PK
    string name
    string email UK
    string password_hash
    timestamp created_at
    timestamp updated_at
  }
  PRODUCTS {
    bigint id PK
    bigint user_id FK
    string name
    string category
    string brand
    string model
    date purchase_date
    decimal purchase_price
    boolean reminder_enabled
    timestamp created_at
    timestamp updated_at
  }
  WARRANTIES {
    bigint id PK
    bigint product_id FK_UK
    int duration_months
    date expiry_date
    timestamp created_at
    timestamp updated_at
  }
  REPAIRS {
    bigint id PK
    bigint product_id FK
    date repair_date
    string description
    string service_centre
    decimal cost
    string status
    timestamp created_at
    timestamp updated_at
  }
  RECEIPTS {
    bigint id PK
    bigint product_id FK
    string original_name
    string stored_name
    string content_type
    bigint size
    timestamp uploaded_at
    timestamp created_at
    timestamp updated_at
  }
```

## 8. Backend Package Structure

| Package | Purpose |
|---|---|
| `com.fixtrack` | Root Spring Boot application entry point (`FixTrackApplication`). |
| `com.fixtrack.config` | Security filter chain, JWT generation/validation (`JwtService`, `JwtFilter`), and `@EnableAsync` thread pool configuration (`AsyncConfig`). |
| `com.fixtrack.controller` | Thin REST controllers delegating HTTP requests to service interfaces and wrapping outputs in `ApiResponse<T>`. |
| `com.fixtrack.dto` | Generic `ApiResponse<T>` wrapper and immutable Java `record` DTOs (`Dtos.java`) isolating API payloads from JPA entities. |
| `com.fixtrack.entity` | Abstract `@MappedSuperclass` `BaseEntity` and JPA entities (`User`, `Product`, `Warranty`, `Repair`, `Receipt`). |
| `com.fixtrack.enumeration` | Domain enums with display labels (`ProductCategory`, `WarrantyStatus`, `RepairStatus`). |
| `com.fixtrack.exception` | Custom `FixTrackException` hierarchy (`ProductNotFoundException`, `WarrantyNotFoundException`, `RepairNotFoundException`, `InvalidWarrantyException`, `ReceiptUploadException`) and `GlobalExceptionHandler`. |
| `com.fixtrack.repository` | Spring Data JPA repository interfaces with owner-scoped query methods. |
| `com.fixtrack.service` | Service interfaces defining business contracts (`AuthService`, `ProductService`, `WarrantyService`, `RepairService`, `ReceiptService`, `DashboardService`, `ReportService`, `ReminderService`). |
| `com.fixtrack.service.impl` | Concrete `@Service` / `@Transactional` business implementations plus `AsyncReportWorker`. |
| `com.fixtrack.util` | Reusable utilities: `DateUtil`, `GenericUtil`, `ProductComparators`, `ReportCounter`, `ReportGenerator`, `ExpenseReportGenerator`, `ExpenseReport`, `ActivityLog`. |
| `com.fixtrack.validation` | Custom Bean Validation annotation `@ValidWarrantyMonths` and `WarrantyMonthsValidator`. |
| `com.fixtrack.demo` | Standalone runnable `main` demos for Core Java syllabus concepts (`WrapperClassDemo`, `ThreadLifecycleDemo`, `SynchronizationDemo`, `SerializationDemo`, `JdbcDemo`). |

## 9. Module-Wise Implementation Plan
1. **Core Domain & Persistence:** `BaseEntity`, enums, explicit-encapsulation entities, repositories.
2. **Validation & Error Handling:** Custom exception hierarchy, `GlobalExceptionHandler`, `ApiResponse<T>`, `@ValidWarrantyMonths`.
3. **Security & Auth:** Stateless JWT (`jjwt 0.12.6`), `JwtFilter`, BCrypt `PasswordEncoder`, `AuthServiceImpl`.
4. **Product & Warranty Engine:** `ProductServiceImpl` + `WarrantyServiceImpl` (expiry calculation, `Period`/`ChronoUnit`, Streams, `Comparable`/`Comparator`).
5. **Repairs & Receipts:** `RepairServiceImpl` (status updates, date bounds) and `ReceiptServiceImpl` (`java.nio.file` safe storage & download).
6. **Analytics, Reports & Reminders:** `DashboardServiceImpl` (`HashMap`, `HashSet`, `ArrayDeque`), `@Async` `ExpenseReportGenerator` (`StringBuilder`, `ReportCounter`), `CompletableFuture` reminder runner.
7. **React Frontend & Documentation:** Vite + React 18 SPA, Postman collection, JUnit tests, academic docs.

## 10. REST API Endpoint List (all under `/api`, wrapped in `ApiResponse<T>` except file download)

| Method | Path | Purpose | Status Codes |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register account (strong password + security question/answer) and issue JWT | `200`, `400`, `409` |
| `POST` | `/api/auth/login` | Authenticate user and issue JWT | `200`, `400`, `401` |
| `POST` | `/api/auth/forgot-password/question` | Fetch security question for registered email | `200`, `400`, `404` |
| `POST` | `/api/auth/forgot-password/verify` | Verify BCrypt security answer and issue one-time `resetToken` | `200`, `400`, `404` |
| `POST` | `/api/auth/reset-password` | Update strong password using verified `resetToken` | `200`, `400` |
| `POST` | `/api/auth/change-password` | Change password for authenticated user (`currentPassword` + `newPassword`) | `200`, `400`, `401` |
| `GET` | `/api/products` | List products (`?status=&category=&sort=`) | `200`, `401` |
| `POST` | `/api/products/extract-receipt` | Extract product metadata from PDF/PNG/JPG receipt (AI / local PDF & OCR fallback) | `200`, `400`, `401`, `413` |
| `POST` | `/api/products` | Create product and 1:1 warranty | `201`, `400`, `401` |
| `GET` | `/api/products/{id}` | Get owned product summary | `200`, `401`, `404` |
| `PUT` | `/api/products/{id}` | Update product and recalculate warranty | `200`, `400`, `401`, `404` |
| `DELETE` | `/api/products/{id}` | Delete product, warranty, repairs, receipts & disk files | `200`, `401`, `404` |
| `GET` | `/api/products/{pid}/repairs` | List product repairs (newest first) | `200`, `401`, `404` |
| `POST` | `/api/products/{pid}/repairs` | Add repair entry with `RepairStatus` | `201`, `400`, `401`, `404` |
| `PUT` | `/api/repairs/{id}` | Update repair status / details | `200`, `400`, `401`, `404` |
| `DELETE` | `/api/repairs/{id}` | Delete repair entry | `200`, `401`, `404` |
| `GET` | `/api/products/{pid}/receipts` | List product receipts | `200`, `401`, `404` |
| `POST` | `/api/products/{pid}/receipts` | Upload PDF/PNG/JPG receipt (max 10 MB) | `201`, `400`, `401`, `404`, `413` |
| `GET` | `/api/receipts/{id}/download` | Inline binary download of receipt | `200`, `401`, `404` |
| `DELETE` | `/api/receipts/{id}` | Delete receipt row and disk file | `200`, `401`, `404` |
| `GET` | `/api/dashboard` | Summary stats, expiring list, top repairs, category spend, brands, activity log | `200`, `401` |
| `GET` | `/api/reports/expenses` | Start `@Async` expense report generation | `202`, `401` |
| `GET` | `/api/reports/{id}` | Fetch async expense report result & `ReportCounter` | `200`, `401`, `404` |
| `POST` | `/api/reminders/run` | Run parallel `CompletableFuture` reminder check | `200`, `401` |

## 11. Testing Strategy
- **Unit Tests (JUnit 5 + Mockito):**
  - `ProductServiceTest`: 24-month active warranty, expiring in 10 days, expired yesterday, 0-month warranty, and stream filtering/sorting.
  - `ReportCounterTest`: Multi-threaded safety with `synchronized` vs unsynchronized counter.
  - `GlobalExceptionHandlerTest`: Mapping custom exceptions and upload limits to HTTP status codes (`400`, `404`, `413`).
- **Integration & API Verification:** Live HTTP tests against PostgreSQL verifying JWT auth (`401`), ownership isolation (`404`), file upload limits (`400`/`413`), concurrent async report counter accuracy, and Postman collection (`docs/FixTrack.postman_collection.json`).
- **Browser UI E2E Verification:** Full flow in Chrome via `http://localhost:5173`.

## 12. Future Enhancements
- Scheduled email / push notifications using `JavaMailSender` + `@Scheduled`.
- QR code generation per product for quick service-centre lookup.
- PDF export of product repair & expense reports.
- Cloud object storage (AWS S3 / GCS) for receipts instead of local `uploads/`.
- Flyway database migrations instead of Hibernate `ddl-auto=update`.

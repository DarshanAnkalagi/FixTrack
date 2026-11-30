# FixTrack: Java Concepts Mapping

This document maps every Java and OOP syllabus concept implemented in FixTrack to its exact file, purpose, code snippet, and viva explanation. Supporting standalone demos in `com.fixtrack.demo` are explicitly marked as **Supporting Demo**.

## 1. Master Concepts Table

| Java Concept | Class / File | Application in FixTrack | Explanation |
|---|---|---|---|
| Classes, objects, overloaded constructors, `this(...)` | `entity/Product.java`, `entity/Repair.java`, `dto/ApiResponse.java` | Instantiating domain objects and API wrappers | Every entity has a no-arg constructor for JPA and convenience constructors chaining via `this(...)`. |
| Encapsulation | `entity/User.java`, `entity/Product.java`, `entity/Warranty.java`, `entity/Repair.java` | Protecting entity invariants | All fields are `private` with explicit getters/setters; setters validate non-blank names and non-negative prices/costs/months (no Lombok). |
| Inheritance & `super` | `entity/BaseEntity.java`, `exception/FixTrackException.java` subclasses | Sharing audit fields & exception behavior | Entities extend `BaseEntity` (`id`, `createdAt`, `updatedAt`); custom exceptions extend `FixTrackException` calling `super(...)`. |
| Abstraction & Interfaces | `service/*.java`, `service.impl/*.java`, `util/ReportGenerator.java` | Decoupling API contracts from implementation | Controllers depend on service interfaces (`ProductService`, etc.); `ReportGenerator` is an abstract class implemented by `ExpenseReportGenerator`. |
| Polymorphism (overriding & overloading) | `config/JwtFilter.java`, `util/ExpenseReportGenerator.java`, `service/impl/WarrantyServiceImpl.java` | Custom filter logic & flexible expiry calculation | `JwtFilter` overrides `doFilterInternal`; `ExpenseReportGenerator` overrides `generate(...)`; `WarrantyService` overloads `calculateExpiry(LocalDate, int)` and `calculateExpiry(Product)`. |
| Packages, access modifiers, `static`, `final` | All packages under `com.fixtrack`, `service/WarrantyService.java`, `util/ActivityLog.java` | Modular layering and constants | `static final EXPIRING_SOON_DAYS = 30`, `MAX_ENTRIES = 10`, immutable `final` fields in `ApiResponse` and `JwtService`. |
| Exception handling (`try-catch-finally`, `throw`/`throws`, `@ControllerAdvice`) | `exception/GlobalExceptionHandler.java`, `service/impl/ReceiptServiceImpl.java` | Consistent JSON errors and safe file cleanup | Custom exceptions (`ProductNotFoundException`, `WarrantyNotFoundException`, `RepairNotFoundException`, `InvalidWarrantyException`, `ReceiptUploadException`) map to HTTP 400/404/413; `try-catch-finally` cleans up failed receipt writes. |
| Enumerations (`enum`) | `enumeration/WarrantyStatus.java`, `RepairStatus.java`, `ProductCategory.java` | Fixed domain states stored as `STRING` | Each enum defines a `displayLabel` field and getter; JPA persists them with `@Enumerated(EnumType.STRING)`. |
| Wrapper classes (`Long`, `Integer`, `Double`, `Boolean`) | `entity/BaseEntity.java`, `dto/Dtos.java`, `demo/WrapperClassDemo.java` (**Supporting Demo**) | Nullable IDs/metrics & wrapper behavior | Production uses `Long`, `Integer`, `Double`, `Boolean` (money uses `BigDecimal`); `WrapperClassDemo` demonstrates parsing, autoboxing, `compare`, and the `-128..127` `Integer` cache `==` pitfall. |
| Generics (including bounded types) | `dto/ApiResponse.java`, `util/GenericUtil.java` | Uniform API envelope & type-safe utilities | `ApiResponse<T>` wraps all JSON endpoints; `GenericUtil` provides `<T extends Comparable<T>> T max(List<T>)` and `<T extends BaseEntity> Optional<T> findById(List<T>, Long)`. |
| Collections (`List`, `ArrayList`, `HashMap`, `HashSet`, `ArrayDeque`) | `service/impl/DashboardServiceImpl.java`, `util/ActivityLog.java`, `util/ExpenseReportGenerator.java` | Analytics grouping, unique brands, activity log | See Section 2 below for why each collection was chosen. |
| Lambdas & Streams | `service/impl/ProductServiceImpl.java`, `DashboardServiceImpl.java`, `ExpenseReportGenerator.java` | Filtering, sorting, grouping, `BigDecimal` totals | Uses `.filter(...)`, `.sorted(...)`, `.map(...)`, `.reduce(BigDecimal.ZERO, BigDecimal::add)`, and `Collectors.groupingBy(...)`. |
| `Comparable` & `Comparator` | `entity/Product.java`, `util/ProductComparators.java` | Natural ordering & multi-criteria sorting | `Product implements Comparable<Product>` by `purchaseDate`; `ProductComparators` defines `BY_PURCHASE_DATE_DESC`, `BY_PRICE_DESC`, `BY_REPAIR_COST_DESC`. |
| `Optional` | `repository/*.java`, `service/impl/ProductServiceImpl.java`, `WarrantyServiceImpl.java`, `RepairServiceImpl.java` | Safe absence handling -> HTTP 404 | Repository lookups return `Optional<T>` and resolve with `.orElseThrow(() -> new ...NotFoundException(...))`. |
| `String` vs `StringBuilder` | `util/ExpenseReportGenerator.java` | Formatting multi-line expense reports | `StringBuilder` appends report lines without creating intermediate immutable `String` objects in loops. |
| Date/Time API (`LocalDate`, `LocalDateTime`, `Period`, `ChronoUnit`) | `service/impl/WarrantyServiceImpl.java`, `util/DateUtil.java`, `entity/BaseEntity.java` | Expiry calculation and remaining duration | `LocalDate.plusMonths(...)`, `ChronoUnit.DAYS.between(...)`, and `Period.between(...)` for `"1 year, 2 months, 5 days"`. |
| Annotations & Custom Validator | `validation/ValidWarrantyMonths.java`, `validation/WarrantyMonthsValidator.java` | Validating warranty duration 0..600 months | Standard Spring/JPA/Validation annotations plus custom `@ValidWarrantyMonths` `ConstraintValidator` on `ProductRequest`. |
| File handling (`java.nio.file`) | `service/impl/ReceiptServiceImpl.java` | Secure PDF/PNG/JPG receipt storage | Uses `Path`, `Files.createDirectories`, `Files.copy`, `Files.deleteIfExists`, try-with-resources `InputStream`, UUID filenames, and `.normalize().startsWith(root)`. |
| Multithreading (`@Async`, `CompletableFuture`, `Thread`) | `config/AsyncConfig.java`, `service/impl/AsyncReportWorker.java`, `ReminderServiceImpl.java`, `demo/ThreadLifecycleDemo.java` (**Supporting Demo**) | Non-blocking reports & parallel reminders | `@Async("fixtrackTaskExecutor")` runs report generation; `CompletableFuture.supplyAsync` processes expiring reminders; `ThreadLifecycleDemo` shows `NEW -> RUNNABLE -> TERMINATED`. |
| Synchronization (`synchronized`) | `util/ReportCounter.java`, `demo/SynchronizationDemo.java` (**Supporting Demo**) | Thread-safe in-memory report counter | `ReportCounter.incrementAndGet()` is `synchronized` so concurrent `@Async` report threads never lose updates. |
| Serialization (`Serializable`, `serialVersionUID`, `transient`) | `util/ExpenseReport.java`, `demo/SerializationDemo.java` (**Supporting Demo**) | Saving/loading `ExpenseReport` byte streams | `ExpenseReport implements Serializable` with `serialVersionUID = 1L` and `transient String runtimeThreadName` (becomes `null` on deserialization). |
| JDBC | `demo/JdbcDemo.java` (**Supporting Demo**), Hibernate over HikariCP | Understanding SQL beneath JPA | `JdbcDemo` uses `DriverManager.getConnection`, `PreparedStatement`, `ResultSet`, `setAutoCommit(false)`, `commit()`, and `rollback()`. |

---

## 2. Detailed Notes & Code Highlights

### A. Why Each Collection Was Chosen
- **`ArrayList` (`Product.repairs`, `Product.receipts`, `DateUtil`):** Fast indexed access and compact memory when iterating or streaming items in order.
- **`HashMap` (`DashboardServiceImpl.expenseByCategory`, `ExpenseReportGenerator.repairByCategory`):** O(1) key lookup/update when aggregating repair totals grouped by category label.
- **`HashSet` (`DashboardServiceImpl.uniqueBrands`):** Automatically deduplicates brand names across a user's products in O(1) average time.
- **`ArrayDeque` (`ActivityLog.userLogs`):** O(1) insertion at the head (`addFirst`) and O(1) eviction at the tail (`removeLast`) for a bounded last-10 activity log, faster and lighter than `LinkedList`.
- **`ConcurrentHashMap` (`ReportServiceImpl`, `ActivityLog`):** Thread-safe concurrent map for storing async report jobs and per-user activity logs without locking the entire map.

### B. `String` vs `StringBuilder`
- `String` in Java is **immutable**: concatenating inside a loop (`s += line`) allocates a new `String` object on every iteration (`O(n^2)` character copying).
- `StringBuilder` (used in `ExpenseReportGenerator`) uses a **mutable** internal character buffer (`O(n)` total), then produces a single immutable `String` via `.toString()` when complete.

### C. Java Thread Synchronization vs Database `@Transactional`
- **`synchronized` (`ReportCounter`):** Protects **in-memory JVM variables** shared across threads inside one application process using an intrinsic object monitor lock. It does **not** coordinate database connections or roll back SQL statements.
- **`@Transactional` (`ProductServiceImpl`, `RepairServiceImpl`, `ReceiptServiceImpl`):** Guarantees **ACID** properties (Atomicity, Consistency, Isolation, Durability) inside **PostgreSQL** via JDBC connection transactions (`setAutoCommit(false)`, `commit()`, `rollback()`). It keeps lazy JPA collections loadable within the transaction (`open-in-view=false`) and rolls back partial DB writes if an exception occurs.

### D. How Hibernate/JPA Uses JDBC Underneath
When `ProductRepository.findByIdAndOwnerEmail(...)` runs, Spring Data JPA delegates to Hibernate, which borrows a `java.sql.Connection` from HikariCP, compiles JPQL into SQL, binds parameters via `PreparedStatement`, executes the query, reads columns from `ResultSet` into `Product` objects, and commits or rolls back the JDBC transaction at the `@Transactional` boundary. `demo/JdbcDemo.java` demonstrates these exact low-level JDBC steps directly.

### E. Key Code Snippets for Viva

1. **Bounded Generics (`GenericUtil.java`):**
```java
public static <T extends Comparable<T>> T max(List<T> items) { ... }
public static <T extends BaseEntity> Optional<T> findById(List<T> entities, Long id) { ... }
```

2. **Streams + `BigDecimal.reduce` + `Period` (`ProductServiceImpl.java` & `DateUtil.java`):**
```java
BigDecimal repairTotal = p.getRepairs().stream()
        .map(Repair::getCost)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
Period period = Period.between(today, expiryDate);
```

3. **Synchronized Counter (`ReportCounter.java`):**
```java
public synchronized int incrementAndGet() {
    count = count + 1;
    return count;
}
```

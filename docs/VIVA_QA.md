# FixTrack: Viva Questions & Answers (42 Questions)

## Section A: Project Overview
**1. Explain your project in 30 seconds.**  
FixTrack is a Smart Warranty & Repair Management System built with React, Spring Boot (Java 17), and PostgreSQL. Users register products they buy, track warranty expiry dates and live statuses (`ACTIVE`, `EXPIRING_SOON`, `EXPIRED`), upload PDF/PNG/JPG receipts, log repairs with status tracking, and view purchase vs. repair expense analytics.

**2. What real-world problem does FixTrack solve?**  
People forget warranty expiry dates, lose paper invoices, and lack a consolidated repair history—making it hard to know if a product is still covered or if repair costs have exceeded 50% of the purchase price.

**3. What is the scope limitation of FixTrack?**  
FixTrack tracks warranty dates and durations entered by the user; it does not connect to external manufacturer warranty verification APIs or send paid SMS/emails.

**4. Why did you remove Lombok in the final version?**  
To keep encapsulation, explicit constructors (`this(...)` / `super(...)`), getters, and validation setters directly visible in the source code for OOPS evaluation and viva inspection.

---

## Section B: OOP Concepts (Classes, Inheritance, Abstraction, Polymorphism)
**5. Where is Encapsulation implemented?**  
In every entity (`User`, `Product`, `Warranty`, `Repair`, `Receipt`) and `ApiResponse<T>`: fields are `private`, accessed only through getters and setters, and setters validate invariants (e.g., `setPurchasePrice` and `setCost` reject negative numbers; `setDurationMonths` rejects `< 0`). Also `ReceiptServiceImpl` keeps the `Path root` upload directory `private`.

**6. How is Inheritance used in FixTrack?**  
`User`, `Product`, `Warranty`, `Repair`, and `Receipt` extend abstract `@MappedSuperclass` `BaseEntity` to inherit `id`, `createdAt`, `updatedAt`, and `equals`/`hashCode`. Custom exceptions extend `FixTrackException` (which extends `RuntimeException`), and `JwtFilter` extends `OncePerRequestFilter`.

**7. What is the role of `super` and `this(...)` in constructors?**  
`super()` / `super(message)` calls the parent constructor in `BaseEntity` and `FixTrackException` subclasses. `this(...)` chains overloaded constructors within the same class, e.g., `Product(...)` 6-arg constructor calling the 7-arg constructor, and `ApiResponse` 3-arg constructor calling the 4-arg constructor.

**8. Difference between an Abstract Class and an Interface in your project?**  
Interfaces (`ProductService`, `WarrantyService`, `ProductRepository`) define pure contracts with no instance state, supporting multiple implementation and Spring proxy injection. Abstract classes (`BaseEntity`, `ReportGenerator`) hold shared state or shared helper methods (`@PrePersist` timestamps in `BaseEntity`, `buildHeader(...)` in `ReportGenerator`) for closely related subclasses.

**9. Give examples of Method Overriding and Method Overloading in FixTrack.**  
- **Overriding:** `JwtFilter.doFilterInternal(...)`, `ExpenseReportGenerator.generate(...)`, `Product.compareTo(...)`, `BaseEntity.equals(...)`/`hashCode()`, and `WarrantyMonthsValidator.isValid(...)`.  
- **Overloading:** `WarrantyService.calculateExpiry(LocalDate, int)` vs `calculateExpiry(Product)`, and `ProductService.list(String)` vs `list(String, WarrantyStatus, ProductCategory, String)`.

**10. Why do you program to interfaces in controllers?**  
Controllers inject `ProductService`, `RepairService`, etc. instead of `ProductServiceImpl`, allowing Spring to wrap implementations in `@Transactional` proxies and making services easy to mock in unit tests.

---

## Section C: Packages, Modifiers, Wrappers & Enums
**11. Why are `static` and `final` used together for constants?**  
`static` makes one shared copy per class (not per object), and `final` prevents reassignment—e.g., `WarrantyService.EXPIRING_SOON_DAYS = 30`, `ActivityLog.MAX_ENTRIES = 10`, and `serialVersionUID = 1L`.

**12. Why use `BigDecimal` for money instead of `double` or `float`?**  
`float` and `double` are binary floating-point types that introduce rounding inaccuracies (e.g., `0.1 + 0.2 != 0.3`). `BigDecimal` provides exact base-10 arithmetic with explicit `RoundingMode.HALF_UP`.

**13. Why do entities use wrapper classes (`Long`, `Integer`, `Boolean`) instead of primitives?**  
`Long id` can be `null` before JPA persists a row; `Integer` and `Boolean` allow Bean Validation (`@NotNull`, `@ValidWarrantyMonths`) and clean JSON/null handling.

**14. Explain the `Integer` cache pitfall shown in `WrapperClassDemo`.**  
`Integer.valueOf(int)` caches values from `-128` to `127`. So `Integer a = 127; Integer b = 127; a == b` is `true`, whereas `128 == 128` is `false` because two separate objects are created. Always compare wrappers with `.equals()`.

**15. Why use Java `enum`s instead of plain Strings for status and category?**  
Enums (`WarrantyStatus`, `RepairStatus`, `ProductCategory`) enforce compile-time type safety, prevent typos, carry display labels (`getDisplayLabel()`), and map cleanly to PostgreSQL via `@Enumerated(EnumType.STRING)`.

**16. Why is `WarrantyStatus` computed at read time instead of stored in the DB?**  
Because `LocalDate.now()` changes every midnight. Storing status in PostgreSQL would become stale overnight unless a batch job updated every row; computing it on read guarantees accuracy.

---

## Section D: Exception Handling & Validation
**17. How does `GlobalExceptionHandler` work?**  
Annotated with `@RestControllerAdvice`, it intercepts exceptions thrown anywhere in controllers or services (`FixTrackException` subclasses, `MethodArgumentNotValidException`, `MaxUploadSizeExceededException`) and returns a uniform `ApiResponse<Void>` JSON body with the right HTTP status (`400`, `401`, `404`, `409`, `413`, `500`).

**18. Why return `404` instead of `403` when User B requests User A's product?**  
Returning `404 Not Found` from `findByIdAndOwnerEmail(id, email)` avoids leaking whether a record ID exists for another user.

**19. What is the difference between `throw` and `throws`?**  
`throw` explicitly throws an exception object at runtime (`throw new ProductNotFoundException(id)`), whereas `throws` declares checked exceptions in a method signature (e.g., `throws IOException` in `ReceiptServiceImpl` constructor and demos).

**20. Why use `try-catch-finally` and try-with-resources in `ReceiptServiceImpl`?**  
Try-with-resources (`try (InputStream in = file.getInputStream())`) closes the upload stream automatically even if an error occurs, and `finally` deletes the copied disk file if saving metadata to PostgreSQL fails.

**21. How does your custom validation annotation `@ValidWarrantyMonths` work?**  
`@ValidWarrantyMonths` uses `@Constraint(validatedBy = WarrantyMonthsValidator.class)`. Spring/Hibernate Validator invokes `isValid(Integer value, ...)` on `ProductRequest`, rejecting `null`, `< 0`, or `> 600` with HTTP `400`.

---

## Section E: Generics, Collections, Streams & Date/Time
**22. How is `ApiResponse<T>` an example of Generics?**  
`T` is a type parameter representing any payload (`AuthResponse`, `ProductResponse`, `List<ProductResponse>`, `Void`), giving compile-time type safety while reusing one response wrapper across every controller.

**23. What is a bounded type parameter? Give an example from `GenericUtil`.**  
`<T extends Comparable<T>> T max(List<T> items)` restricts `T` to types that implement `Comparable<T>`, and `<T extends BaseEntity> Optional<T> findById(List<T>, Long)` restricts `T` to entities with `getId()`.

**24. Why did you choose `ArrayList`, `HashMap`, `HashSet`, and `ArrayDeque`?**  
- `ArrayList`: ordered list of products/repairs with fast iteration.  
- `HashMap`: O(1) aggregation of repair spend by category.  
- `HashSet`: deduplicating user product brands in O(1).  
- `ArrayDeque`: O(1) `addFirst`/`removeLast` for the bounded last-10 `ActivityLog`.

**25. Difference between `Comparable` and `Comparator`?**  
`Comparable` defines one **natural** ordering inside the class (`Product implements Comparable<Product>` by purchase date via `compareTo`). `Comparator` defines **external** alternate orderings (`ProductComparators.BY_PRICE_DESC`, `BY_REPAIR_COST_DESC`) without modifying `Product`.

**26. What is the difference between `String` and `StringBuilder`?**  
`String` is immutable—repeated concatenation creates many temporary objects. `StringBuilder` (used in `ExpenseReportGenerator`) modifies an internal mutable buffer in place, which is much faster for building multi-line text reports.

**27. How do `LocalDate`, `ChronoUnit`, and `Period` differ in FixTrack?**  
`LocalDate` stores calendar dates without timezones (`purchaseDate`, `expiryDate`). `ChronoUnit.DAYS.between` gives total exact days remaining (used for the 30-day threshold), while `Period.between` breaks duration into human-friendly years, months, and days (`"1 year, 2 months, 5 days"`).

**28. Why use `Optional` instead of returning `null`?**  
`Optional<Product>` forces callers to handle missing records explicitly with `.orElseThrow(() -> new ProductNotFoundException(id))`, preventing `NullPointerException`.

---

## Section F: Multithreading, Synchronization, Serialization & JDBC
**29. How does `@Async` expense report generation work?**  
`AsyncConfig` enables `@Async` with a `ThreadPoolTaskExecutor` (`fixtrack-async-`). `ReportServiceImpl` loads a DTO snapshot inside `@Transactional` and calls `AsyncReportWorker.generateAsync(...)` on a separate Spring bean so the proxy executes it in a background worker thread while the API immediately returns `202 Accepted` with a `reportId`.

**30. Why did you put `@Async` on `AsyncReportWorker` instead of inside `ReportServiceImpl`?**  
Spring `@Async` works through dynamic proxies. Calling an `@Async` method within the same class (`this.method()`) bypasses the proxy and runs synchronously; placing it on `AsyncReportWorker` ensures true background execution.

**31. How does `ReminderServiceImpl` process reminders in parallel?**  
It filters `EXPIRING_SOON` products where `reminderEnabled` is `true`, submits each reminder task with `CompletableFuture.supplyAsync(..., executor)` on `fixtrackTaskExecutor`, and joins all futures to collect the processed messages.

**32. Explain the Thread lifecycle shown in `ThreadLifecycleDemo`.**  
`new Thread(runnable)` puts the thread in `NEW`. Calling `start()` allocates a new call stack and moves it to `RUNNABLE`. Once `run()` completes, it enters `TERMINATED`. Calling `run()` directly would execute synchronously on the `main` thread without creating a new thread.

**33. What problem does `synchronized` solve in `ReportCounter`?**  
`count = count + 1` is three steps (read, add, write). Without `synchronized`, two threads can read the same value and overwrite each other (lost update). `synchronized` ensures mutual exclusion so only one thread increments `count` at a time.

**34. What is the difference between Java `synchronized` and `@Transactional`?**  
`synchronized` locks **in-memory JVM objects** across threads in one JVM process. `@Transactional` manages **PostgreSQL ACID transactions** via JDBC (`commit`/`rollback` and MVCC isolation), coordinating database consistency across concurrent requests safely without blocking unrelated users.

**35. Why is `synchronized` NOT used on database service methods?**  
Because database concurrency is already handled safely by PostgreSQL transactions and row-level isolation; putting `synchronized` on Spring service methods would serialize all users globally and hurt throughput without protecting multi-instance deployments.

**36. What are `Serializable`, `serialVersionUID`, and `transient` in `ExpenseReport`?**  
`Serializable` marks a class eligible for `ObjectOutputStream`/`ObjectInputStream`. `serialVersionUID` verifies class version compatibility during deserialization. `transient` excludes a field (`runtimeThreadName`) from serialization so it restores as `null`.

**37. How does JPA/Hibernate relate to JDBC?**  
Hibernate sits on top of JDBC. Under the hood, Hibernate obtains a JDBC `Connection` from HikariCP, executes SQL via `PreparedStatement`, maps `ResultSet` rows to entity objects, and commits/rolls back JDBC transactions. `JdbcDemo` demonstrates those raw JDBC calls directly.

---

## Section G: Security, File Handling & Testing
**38. How does stateless JWT authentication work in FixTrack?**  
On login/register, `JwtService` signs an HS256 JWT containing the user's email and 24-hour expiration. On each API call, `JwtFilter` reads `Authorization: Bearer <token>`, validates the signature, and sets the `Authentication` in `SecurityContextHolder`. No HTTP session is stored on the server.

**39. Why is `JwtFilter` instantiated inside `SecurityConfig` instead of annotated with `@Component`?**  
If a `OncePerRequestFilter` is a `@Component`, Spring Boot auto-registers it as a servlet filter *and* `SecurityConfig` registers it in the security chain, causing it to execute twice per request.

**40. Why do you configure `spring.jpa.open-in-view=false`?**  
To prevent database connections from remaining open during HTTP serialization/view rendering. All lazy relationships (`product.getRepairs()`, `product.getReceipts()`) must be loaded deliberately inside `@Transactional` service methods.

**41. How do you prevent path-traversal and unsafe uploads for receipts?**  
We whitelist MIME types (`application/pdf`, `image/png`, `image/jpeg`), enforce a 10 MB size cap (`413`), ignore client filenames on disk by saving under `UUID.randomUUID() + safeExt`, and verify `path.normalize().startsWith(root)` before reading or deleting.

**42. Why is there an HTTP `401` entry point instead of Spring Security's default `403`?**  
By default, Spring Security returns `403 Forbidden` when an anonymous request hits an authenticated endpoint. Customizing `authenticationEntryPoint` returns `401 Unauthorized` with `{ "success": false, "message": "Authentication required" }` so the React client cleanly redirects to `/login`.

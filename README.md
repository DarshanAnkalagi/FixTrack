# FixTrack: Smart Warranty & Repair Management System

**Course:** Object-Oriented Programming (OOPS) / Java Mini Project

## Team

| # | USN | Name |
|---|---|---|
| 1 | 1WA25CS063 | Darshan Ankalagi |
| 2 | 1WA25CS097 | Hruthya C V |
| 3 | 1WA25CS095 | Hemanth Nagesh |
| 4 | 1WA25CS094 | Hemanth G |

## Description

FixTrack is a full-stack web application where individuals register purchased products (electronics, home appliances, gadgets, furniture), track warranty expiry dates, upload purchase receipts, log repair history with status tracking, and view purchase vs. repair expense analytics.

**Scope note:** FixTrack tracks warranty data entered by the user. It does not verify manufacturer warranties or send external paid emails.

## Tech Stack

- **Frontend:** React 18, Vite, React Router, plain CSS (`http://localhost:5173`)
- **Backend:** Java 17, Spring Boot 3.3.5, Spring Web, Spring Security (stateless JWT via `jjwt 0.12.6`), Spring Data JPA / Hibernate, Bean Validation (no Lombok; explicit constructors, getters, and setters)
- **Database:** PostgreSQL (`fixtrack`) + local `uploads/` folder for receipt files
- **Build & Testing:** Maven, npm, JUnit 5, Postman (`docs/FixTrack.postman_collection.json`)

## Environment Variables (with safe local defaults)

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/fixtrack` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | PostgreSQL username |
| `DB_PASSWORD` | `postgres` | PostgreSQL password |
| `JWT_SECRET` | Base64 local dev key in `application.properties` | HS256 JWT signing key (32+ bytes) |
| `JWT_EXPIRATION_MS` | `86400000` | JWT validity (24 hours) |
| `UPLOAD_DIR` | `uploads` | Local folder for receipt files |
| `CORS_ORIGIN` | `http://localhost:5173` | Allowed frontend origin |
| `RESET_EXPIRATION_MINUTES` | `10` | Expiry window for verified password-reset sessions |

## Running the Project

### Prerequisites
- JDK 17+, Maven 3.9+, Node.js 18+, PostgreSQL 15+

### 1. Database Setup
Create the PostgreSQL database:
```bash
createdb -U postgres fixtrack
```
Tables are created and updated automatically by Hibernate (`spring.jpa.hibernate.ddl-auto=update`).

### 2. Backend (Port 8080)
```bash
cd backend
mvn clean package       # compiles and runs JUnit tests
mvn spring-boot:run     # starts REST API at http://localhost:8080
```

### 3. Frontend (Port 5173)
```bash
cd frontend
npm install
npm run dev             # starts React SPA at http://localhost:5173 (proxies /api -> :8080)
```
*(On Windows PowerShell, use `npm.cmd install` and `npm.cmd run dev` if script execution policy blocks `npm.ps1`.)*

### 4. Supporting Java Demos (`com.fixtrack.demo`)
After `mvn compile` (or `mvn package`), each standalone viva demo can be run from `backend/target/classes`:
```bash
java -cp target/classes com.fixtrack.demo.WrapperClassDemo
java -cp target/classes com.fixtrack.demo.ThreadLifecycleDemo
java -cp target/classes com.fixtrack.demo.SynchronizationDemo
java -cp target/classes com.fixtrack.demo.SerializationDemo
# JdbcDemo also needs the PostgreSQL JDBC driver jar on the classpath
```

## Documentation Deliverables

- [Project Document](file:///d:/Acadamic%20Projects/Fixtrack/docs/PROJECT_DOCUMENT.md) — Abstract, architecture, ER diagram, package descriptions, API list, testing strategy
- [Java Concepts Mapping](file:///d:/Acadamic%20Projects/Fixtrack/docs/JAVA_CONCEPTS_MAPPING.md) — Code locations, snippets, and viva explanations for every Java syllabus concept
- [Viva Q&A](file:///d:/Acadamic%20Projects/Fixtrack/docs/VIVA_QA.md) — 42 viva questions and concise answers
- [Postman Collection](file:///d:/Acadamic%20Projects/Fixtrack/docs/FixTrack.postman_collection.json) — Importable API test suite

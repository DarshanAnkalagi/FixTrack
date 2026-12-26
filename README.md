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

FixTrack is a production-ready full-stack web application where individuals register purchased products (electronics, home appliances, gadgets, furniture), track warranty expiry dates, store purchase receipts securely in private cloud object storage, log repair history with status tracking, and view purchase vs. repair expense analytics.

**Scope note:** FixTrack tracks warranty data entered by the user. It does not verify manufacturer warranties or send external paid emails.

## Tech Stack

- **Frontend:** React 18, Vite, React Router, plain CSS (Vercel-ready via `VITE_API_URL` & `frontend/vercel.json`)
- **Backend:** Java 17, Spring Boot 3.3.5, Spring Web, Spring Security (stateless JWT via `jjwt 0.12.6`), Spring Data JPA / Hibernate, Flyway migrations, Bean Validation (no Lombok; explicit constructors, getters, and setters)
- **Database:** PostgreSQL (local dev or **Neon PostgreSQL** in production with `ddl-auto=validate`)
- **Document Storage:** S3-compatible private cloud bucket (**Neon Object Storage** / Cloudflare R2 / Backblaze B2 / AWS S3 via AWS SDK v2) in production; `uploads/` local fallback strictly for local dev
- **Receipt OCR / AI Extraction:** Apache PDFBox (digital PDFs & scanned PDF rendering) + Linux Tesseract OCR / Windows WinRT OCR + optional Gemini Multimodal AI (`GEMINI_API_KEY`)
- **Build & Testing:** Maven, npm, JUnit 5, Postman (`docs/FixTrack.postman_collection.json`)

## Environment Variables

Copy [backend/.env.example](backend/.env.example) and [frontend/.env.example](frontend/.env.example) for reference (never commit `.env` or real credentials).

| Variable | Default (Local) | Purpose |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | *(unset locally; `prod` on Render)* | `prod` enforces `STORAGE_MODE=s3` and `ddl-auto=validate` |
| `PORT` | `8080` | HTTP port (`Render` sets `PORT` automatically) |
| `DB_URL` | `jdbc:postgresql://localhost:5432/fixtrack` | PostgreSQL JDBC URL (use `?sslmode=require` on Neon) |
| `DB_USERNAME` / `DB_PASSWORD` | *(required)* | Database credentials |
| `JWT_SECRET` | *(required)* | Base64 HS256 JWT signing key (32+ bytes decoded) |
| `JWT_EXPIRATION_MS` | `86400000` | JWT validity (24 hours) |
| `CORS_ORIGIN` | `http://localhost:5173` | Comma-separated allowed frontend URLs |
| `STORAGE_MODE` | `local` | `s3` in production; `local` for local dev |
| `STORAGE_ENDPOINT` / `STORAGE_REGION` / `STORAGE_BUCKET` | *(empty locally)* | S3/Neon Object Storage endpoint, region, and private bucket |
| `STORAGE_ACCESS_KEY` / `STORAGE_SECRET_KEY` | *(empty locally)* | Private bucket credentials |
| `STORAGE_PATH_STYLE` | `true` | Path-style S3 addressing (required for Neon Object Storage) |
| `MAX_USERS` / `MAX_DOCS_PER_USER` | `100` / `20` | Initial user cap and per-user receipt limit |
| `MAX_FILE_SIZE_BYTES` / `MAX_BYTES_PER_USER` / `MAX_TOTAL_STORAGE_BYTES` | `2097152` (2 MB) / `41943040` (40 MB) / `2147483648` (2 GB) | Size limits enforced on backend |
| `ADMIN_MONITOR_KEY` | *(empty locally)* | `X-Admin-Key` secret for `GET /api/admin/storage-usage` |
| `GEMINI_API_KEY` | *(optional / blank)* | Enables Gemini Vision AI receipt scanning; falls back to PDFBox + Tesseract/Windows OCR |
| `VITE_API_URL` | *(empty locally; proxy `/api`)* | Backend base URL for Vercel frontend builds |

## Running Locally

### Prerequisites
- JDK 17+, Maven 3.9+, Node.js 18+, PostgreSQL 15+

### 1. Database Setup
Create the PostgreSQL database (`fixtrack`). Flyway runs [V1__init_schema.sql](backend/src/main/resources/db/migration/V1__init_schema.sql) and [V2__cloud_receipt_metadata.sql](backend/src/main/resources/db/migration/V2__cloud_receipt_metadata.sql) automatically on startup without overwriting existing data.

### 2. Backend (Port 8080)
```bash
cd backend
export DB_USERNAME=postgres DB_PASSWORD=postgres JWT_SECRET=<base64-secret>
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
```

## Documentation & Deployment Guides

- [Deployment Guide (Vercel + Render + Neon)](docs/DEPLOYMENT_GUIDE.md) — Step-by-step cloud deployment and environment variable checklist
- [Backup & Recovery Plan](docs/BACKUP_AND_RECOVERY.md) — Automated PostgreSQL + cloud storage backups, 5–10 year retention policy, verification, and disaster recovery restore steps
- [Project Document](docs/PROJECT_DOCUMENT.md) — Abstract, architecture, ER diagram, package descriptions, API list, testing strategy
- [Java Concepts Mapping](docs/JAVA_CONCEPTS_MAPPING.md) — Code locations, snippets, and viva explanations for every Java syllabus concept
- [Viva Q&A](docs/VIVA_QA.md) — 42 viva questions and concise answers
- [Postman Collection](docs/FixTrack.postman_collection.json) — Importable API test suite

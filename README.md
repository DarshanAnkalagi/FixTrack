# FixTrack — Smart Warranty, Receipt & Repair Management System

[![Live Application](https://img.shields.io/badge/Live%20Application-FixTrack-2563eb?style=for-the-badge)](https://fix-track-wine.vercel.app/)

> **Live Demo:** **[https://fix-track-wine.vercel.app/](https://fix-track-wine.vercel.app/)** — Click **[Live Application](https://fix-track-wine.vercel.app/)** to open the deployed app (React + Vite on Vercel → Spring Boot Docker API on Render → Neon PostgreSQL & Neon Object Storage).
> *(Note: The backend runs on Render's free tier, so the first request after 15 minutes of inactivity may take ~30–60 seconds to wake up.)*

**Course:** Object-Oriented Programming (OOPS) / Java Full-Stack Mini Project

---

## Project Overview

**FixTrack** is a production-deployed, multi-user full-stack web application that helps individuals register purchased products (electronics, home appliances, gadgets, furniture), track live warranty countdowns, securely archive purchase receipts in private cloud storage, log repair history, and analyze total repair vs. purchase spend.

**Problems Solved:** Forgotten warranty expiry dates, lost paper bills, missing repair histories, and no visibility into whether repair costs have exceeded a product's value.  
**Scope Note:** FixTrack tracks warranty details entered or scanned by the user; it does not query manufacturer databases or send paid notification emails.

---

## Key Features

- **AI & OCR Receipt Auto-Fill:** Upload a PDF, PNG, or JPG invoice to automatically extract product name, brand, model, category, purchase date, price, and warranty duration via **Gemini AI** (`GEMINI_API_KEY`) with automatic fallback to **Apache PDFBox** (digital PDFs + scanned-PDF page rendering) and **Tesseract OCR** (Linux production) / Windows OCR (local dev), highlighting any missing fields for quick manual entry.
- **Persistent Private Document Vault (Neon S3):** Stores uploaded receipts (`PDF`, `PNG`, `JPG`, max `2 MB` per file, `20` files per user) in a private **Neon Object Storage (Neon S3)** bucket using owner-scoped UUID keys—never exposed via public URLs and always served through JWT-authenticated ownership checks.
- **Live Warranty & Expense Analytics:** Dynamically computes `ACTIVE`, `EXPIRING_SOON` (≤ 30 days), and `EXPIRED` warranty status using Java `Period` and `ChronoUnit`, highlights products whose repairs reach ≥ 50% of purchase price, groups repair spend by category, and generates multi-threaded async text expense reports (`@Async` + `StringBuilder` + `synchronized` `ReportCounter`).
- **Secure Authentication & Multi-Tenant Isolation:** Stateless JWT authentication (`jjwt 0.12.6`), BCrypt password and security-question hashing, strong password policy validation, owner-scoped repository queries (`404` on cross-user access), storage quota enforcement, and an `X-Admin-Key`-protected storage monitoring endpoint (`/api/admin/storage-usage`).
- **Automated Backup & Disaster Recovery:** Daily scheduled GitHub Actions backup (`pg_dump` v18 via PGDG + `pg_restore --list` verification + SHA-256 checksum + non-destructive `rclone copy` off-site mirror), documented in [docs/BACKUP_AND_RECOVERY.md](docs/BACKUP_AND_RECOVERY.md).

---

## Technology Stack

| Layer | Technologies |
|---|---|
| **Frontend** | React 18, Vite, React Router DOM, plain CSS (`VITE_API_URL` + SPA rewrites on **Vercel**) |
| **Backend** | Java 17, Spring Boot 3.3.5, Spring Web, Spring Security (stateless JWT), Spring Data JPA / Hibernate, Bean Validation (explicit constructors, getters & setters—no Lombok) |
| **Database** | **Neon PostgreSQL** (PostgreSQL 18 in production with **Flyway** migrations & `ddl-auto=validate`) |
| **Object Storage** | **Neon Object Storage (Neon S3)** private bucket (`software.amazon.awssdk:s3` with path-style addressing; `uploads/` local fallback for local dev only) |
| **OCR & AI** | **Gemini AI** (`gemini-2.5-flash` multimodal API), **Apache PDFBox 3.0.3**, **Tesseract OCR** (Linux Docker on **Render**) |
| **Testing & CI/CD** | JUnit 5, Maven, Postman ([docs/FixTrack.postman_collection.json](docs/FixTrack.postman_collection.json)), Docker, GitHub Actions |

---

## Architecture & Cloud Deployment

```text
User Browser
   │
   ▼
Vercel (React 18 + Vite SPA)  ──►  https://fix-track-wine.vercel.app/
   │  HTTPS + Bearer JWT (VITE_API_URL, CORS restricted to Vercel origin)
   ▼
Render Web Service (Docker: Eclipse Temurin JRE 17 + Spring Boot + Tesseract OCR)
   ├──► Neon PostgreSQL (neondb · Flyway V1/V2 · HikariCP · ddl-auto=validate)
   ├──► Neon Object Storage (Neon S3 private bucket: uploads · AWS SDK v2)
   └──► Gemini AI API (optional multimodal extraction, offline PDFBox/Tesseract fallback)
```

- **Backend Container ([backend/Dockerfile](backend/Dockerfile) & [render.yaml](render.yaml)):** Multi-stage Maven build running Java 17 with `-XX:MaxRAMPercentage=75.0`, `tesseract-ocr`, and `/api/health` readiness monitoring.
- **Database Migrations:** Non-destructive Flyway SQL migrations ([V1__init_schema.sql](backend/src/main/resources/db/migration/V1__init_schema.sql), [V2__cloud_receipt_metadata.sql](backend/src/main/resources/db/migration/V2__cloud_receipt_metadata.sql)) plus [NeonDatabaseUrlPostProcessor.java](backend/src/main/java/com/fixtrack/config/NeonDatabaseUrlPostProcessor.java) for automatic JDBC URI normalization and direct non-pooler Flyway routing.
- **Deployment & Backup Guides:** [docs/DEPLOYMENT_GUIDE.md](docs/DEPLOYMENT_GUIDE.md) · [docs/BACKUP_AND_RECOVERY.md](docs/BACKUP_AND_RECOVERY.md)

---

## Team

| # | USN | Name |
|---|---|---|
| 1 | 1WA25CS063 | Darshan Ankalagi |
| 2 | 1WA25CS097 | Hruthya C V |
| 3 | 1WA25CS095 | Hemanth Nagesh |
| 4 | 1WA25CS094 | Hemanth G |

---

## Running Locally

### Prerequisites
- JDK 17+, Maven 3.9+, Node.js 18+, PostgreSQL 15+

### Environment Variables
Reference templates are provided in [backend/.env.example](backend/.env.example) and [frontend/.env.example](frontend/.env.example). Never commit real `.env` files, passwords, or keys.

| Variable | Local Default | Purpose |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | *(unset locally; `prod` on Render)* | `prod` enforces `STORAGE_MODE=s3` and `ddl-auto=validate` |
| `PORT` | `8080` | HTTP server port |
| `DB_URL` | `jdbc:postgresql://localhost:5432/fixtrack` | PostgreSQL JDBC URL (also accepts Neon `postgresql://` URIs) |
| `DB_USERNAME` / `DB_PASSWORD` | *(required locally unless in URI)* | PostgreSQL credentials |
| `JWT_SECRET` | *(required)* | Base64 HS256 JWT signing key (32+ bytes decoded) |
| `CORS_ORIGIN` | `http://localhost:5173` | Comma-separated allowed frontend origins |
| `STORAGE_MODE` | `local` | `s3` (Neon S3 / R2 / S3) in production; `local` for local dev |
| `STORAGE_ENDPOINT` / `STORAGE_REGION` / `STORAGE_BUCKET` | *(bucket default: `uploads`)* | Neon S3 endpoint, region, and private bucket |
| `STORAGE_ACCESS_KEY` / `STORAGE_SECRET_KEY` | *(empty locally)* | S3 credentials (or `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY`) |
| `MAX_USERS` / `MAX_DOCS_PER_USER` / `MAX_FILE_SIZE_BYTES` | `100` / `20` / `2097152` | User cap, per-user doc limit, and 2 MB max file size |
| `ADMIN_MONITOR_KEY` | *(empty locally)* | `X-Admin-Key` header for `GET /api/admin/storage-usage` |
| `GEMINI_API_KEY` | *(optional)* | Enables Gemini Vision receipt scanning |
| `VITE_API_URL` | *(empty locally; uses `/api` proxy)* | Backend URL for production Vercel builds |

### 1. Database Setup
Create a local PostgreSQL database (`fixtrack`). Flyway automatically runs `V1__init_schema.sql` and `V2__cloud_receipt_metadata.sql` on startup without overwriting existing data.

### 2. Backend (Port `8080`)
```bash
cd backend
export DB_USERNAME=postgres DB_PASSWORD=postgres JWT_SECRET=<base64-32-byte-secret>
mvn clean package       # compiles and runs JUnit 5 test suite
mvn spring-boot:run     # starts REST API at http://localhost:8080
```

### 3. Frontend (Port `5173`)
```bash
cd frontend
npm install
npm run dev             # starts React SPA at http://localhost:5173 (proxies /api -> :8080)
```
*(On Windows PowerShell, use `npm.cmd install` and `npm.cmd run dev` if script execution policy blocks `npm.ps1`.)*

### 4. Supporting Java Syllabus Demos (`com.fixtrack.demo`)
After `mvn compile`, run standalone Java concept demos from `backend/`:
```bash
java -cp target/classes com.fixtrack.demo.WrapperClassDemo
java -cp target/classes com.fixtrack.demo.ThreadLifecycleDemo
java -cp target/classes com.fixtrack.demo.SynchronizationDemo
java -cp target/classes com.fixtrack.demo.SerializationDemo
```

---

## Documentation & Academic Deliverables

- [Deployment Guide (Vercel + Render + Neon)](docs/DEPLOYMENT_GUIDE.md) — Cloud setup and environment variable checklist
- [Backup & Recovery Plan](docs/BACKUP_AND_RECOVERY.md) — Automated PostgreSQL 18 + S3 backups, 5–10 year retention policy, and restore steps
- [Project Document](docs/PROJECT_DOCUMENT.md) — Abstract, architecture, ER diagram, package structure, API list, and testing strategy
- [Java Concepts Mapping](docs/JAVA_CONCEPTS_MAPPING.md) — Code locations, snippets, and viva explanations for OOP & Core Java concepts
- [Viva Q&A](docs/VIVA_QA.md) — 42 technical evaluation questions and answers
- [Postman Collection](docs/FixTrack.postman_collection.json) — Importable API test suite

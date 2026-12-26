# FixTrack Production Deployment Guide (Vercel + Render + Neon)

This guide deploys FixTrack publicly for ~100 users so product records, warranty expiry dates, repairs, and uploaded PDF/JPG/PNG receipts persist for **5–10 years** independently of any personal computer or Render's ephemeral disk.

---

## 1. Architecture Overview

```
Browser (User)
   │
   ├──► Vercel (React 18 + Vite SPA, vercel.json SPA rewrites)
   │         VITE_API_URL = https://<your-backend>.onrender.com
   │
   └──► Render Web Service (Docker: Java 17 + Spring Boot 3.3.5 + Tesseract OCR)
             ├──► Neon PostgreSQL (users, products, warranties, repairs, receipt metadata via Flyway)
             └──► Neon Object Storage (Private S3 bucket; zero public URLs; all downloads JWT + owner checked)
                       ▲
                       └── Daily GitHub Actions Backup → Independent Cloudflare R2 / Backblaze B2 vault
```

---

## 2. Production Environment Variables Checklist

### Render (Backend Web Service)

| Variable | Required | Recommended / Example Value | Notes |
|---|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Yes | `prod` | Forces `STORAGE_MODE=s3` and `ddl-auto=validate` |
| `DB_URL` | Yes | `jdbc:postgresql://<neon-host>/neondb?sslmode=require` (or paste `postgresql://...` directly) | `NeonDatabaseUrlPostProcessor` supports both JDBC and Neon `postgresql://` URIs |
| `DB_USERNAME` | Optional if in URI | *(from Neon Connect)* | Auto-parsed if included in `DB_URL` |
| `DB_PASSWORD` | Optional if in URI | *(from Neon Connect)* | Auto-parsed if included in `DB_URL` |
| `JWT_SECRET` | Yes | *(48-byte Base64 random string)* | Generate via `openssl rand -base64 48` |
| `JWT_EXPIRATION_MS` | Yes | `86400000` | 24 hours |
| `CORS_ORIGIN` | Yes | `https://your-app.vercel.app` | Comma-separated if multiple domains; no trailing `/` |
| `STORAGE_MODE` | Yes | `s3` | Disables ephemeral local disk |
| `STORAGE_PROVIDER_NAME` | Yes | `NEON_S3` | Or `CLOUDFLARE_R2` / `BACKBLAZE_B2` / `AWS_S3` |
| `STORAGE_ENDPOINT` | Yes | `https://<branch>.storage.<region>.aws.neon.tech` | Neon Object Storage `AWS_ENDPOINT_URL_S3` |
| `STORAGE_REGION` | Yes | `ap-southeast-1` | Match your Neon bucket region (`AWS_REGION`) |
| `STORAGE_BUCKET` | Yes | `uploads` | **Private** bucket name (`neon.ts`) |
| `STORAGE_ACCESS_KEY` | Yes | `nak_...` | Neon `AWS_ACCESS_KEY_ID` |
| `STORAGE_SECRET_KEY` | Yes | `nsk_...` | Neon `AWS_SECRET_ACCESS_KEY` |
| `STORAGE_PATH_STYLE` | Yes | `true` | Required by Neon Object Storage |
| `MAX_USERS` | Yes | `100` | Initial account cap |
| `MAX_FILE_SIZE_BYTES` | Yes | `2097152` | 2 MB max individual receipt |
| `MAX_MULTIPART_SIZE` | Yes | `2MB` | Spring multipart file cap |
| `MAX_MULTIPART_REQUEST_SIZE` | Yes | `3MB` | Spring multipart request cap |
| `MAX_DOCS_PER_USER` | Yes | `20` | 20 documents per user |
| `MAX_BYTES_PER_USER` | Yes | `41943040` | 40 MB per user |
| `MAX_TOTAL_STORAGE_BYTES` | Yes | `2147483648` | 2 GB global target |
| `ADMIN_MONITOR_KEY` | Yes | *(random 32+ char secret)* | Header `X-Admin-Key` for `/api/admin/storage-usage` |
| `GEMINI_API_KEY` | Optional | *(from Google AI Studio)* | Enables Gemini Vision for handwritten bills; falls back to PDFBox + Tesseract |

### Vercel (Frontend Static Site)

| Variable | Required | Value |
|---|---|---|
| `VITE_API_URL` | Yes | `https://your-fixtrack-backend.onrender.com` (no trailing slash) |

---

## 3. Step-by-Step Deployment

### Step 1: Verify Neon PostgreSQL (`neondb`) & Private Neon Object Storage (`uploads`)
1. Open [Neon Console](https://console.neon.tech/) and select your `FixTrack` project (`ancient-morning-40941499`, branch `production`, database `neondb`).
2. Copy the connection string (`DATABASE_URL` or `DATABASE_URL_UNPOOLED` from `.env.local` / Neon **Connect**).
   - You can paste Neon's `postgresql://user:pass@<neon-host>/neondb?sslmode=require` URI directly into Render's `DB_URL`, **or** use `jdbc:postgresql://<neon-host>/neondb?sslmode=require` with separate `DB_USERNAME` and `DB_PASSWORD`.
3. In the same Neon project → `production` branch → **Object storage**, ensure your **`uploads`** bucket exists with access level **Private** (never Public Read!).
4. Copy `AWS_ENDPOINT_URL_S3`, `AWS_REGION`, `AWS_ACCESS_KEY_ID`, and `AWS_SECRET_ACCESS_KEY` (from `.env.local` or Neon **Connect → Storage**) into Render's `STORAGE_ENDPOINT`, `STORAGE_REGION`, `STORAGE_ACCESS_KEY`, and `STORAGE_SECRET_KEY` (with `STORAGE_BUCKET=uploads`).
   - *Alternative if you ever add another S3 provider:* Create a private bucket on **Cloudflare R2** or **Backblaze B2** and update `STORAGE_*` (no code changes needed).

### Step 2: Push Clean Code to GitHub
Before deploying, ensure no `.env`, `uploads/`, or secrets are staged (`git status`), then commit and push to `https://github.com/DarshanAnkalagi/FixTrack.git`.

### Step 3: Deploy Backend on Render (Docker + Java 17 + Tesseract OCR)
1. Sign in to [Render Dashboard](https://dashboard.render.com/).
2. Either click **New + → Blueprint** (select your repo to load [render.yaml](file:///d:/Acadamic%20Projects/Fixtrack/render.yaml)), or **New + → Web Service**:
   - **Root Directory:** `backend`
   - **Language / Runtime:** `Docker`
   - **Dockerfile Path:** `./Dockerfile`
   - **Instance Type:** `Free` (note: Render free instances sleep after 15 min idle and take ~30–60s to cold-start; user DB and S3 receipts remain 100% preserved)
   - **Health Check Path:** `/api/health`
3. Add all environment variables from Section 2 (`SPRING_PROFILES_ACTIVE=prod`, `DB_*`, `JWT_SECRET`, `STORAGE_*`, `ADMIN_MONITOR_KEY`, temporary `CORS_ORIGIN=http://localhost:5173`).
4. Deploy and wait until `GET https://<your-backend>.onrender.com/api/health` returns HTTP `200`:
   ```json
   {
     "success": true,
     "data": {
       "status": "UP",
       "database": "UP",
       "storageProvider": "NEON_S3",
       "persistentCloudStorage": true,
       "tesseractAvailable": true
     }
   }
   ```
   Flyway will automatically create/validate all tables (`V1__init_schema.sql`, `V2__cloud_receipt_metadata.sql`) on Neon without touching existing data.

### Step 4: Deploy Frontend on Vercel
1. Sign in to [Vercel](https://vercel.com/) → **Add New → Project** → import `DarshanAnkalagi/FixTrack`.
2. Configure Build Settings:
   - **Root Directory:** `frontend`
   - **Framework Preset:** `Vite`
   - **Build Command:** `npm run build`
   - **Output Directory:** `dist`
3. Add Environment Variable:
   - `VITE_API_URL` = `https://<your-backend>.onrender.com`
4. Click **Deploy** and note your Vercel URL (e.g., `https://fixtrack.vercel.app`).

### Step 5: Finalize CORS & Enable Backups
1. In Render → **Environment**, set `CORS_ORIGIN` to your exact Vercel URL (`https://fixtrack.vercel.app`). Render will automatically redeploy with the updated origin.
2. Verify admin storage monitoring from your terminal:
   ```bash
   curl -H "X-Admin-Key: <YOUR_ADMIN_MONITOR_KEY>" \
     https://<your-backend>.onrender.com/api/admin/storage-usage
   ```
3. Configure GitHub Repository Secrets (`NEON_DATABASE_URL`, `PRIMARY_S3_*`, `BACKUP_S3_*`) as documented in [BACKUP_AND_RECOVERY.md](file:///d:/Acadamic%20Projects/Fixtrack/docs/BACKUP_AND_RECOVERY.md) so daily automated PostgreSQL + document backups start immediately.

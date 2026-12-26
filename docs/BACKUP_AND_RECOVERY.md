# FixTrack Backup, Retention & Disaster Recovery Plan (5–10 Year Preservation)

FixTrack is designed for ~100 users storing warranty data and receipt documents (2 MB max per file, 20 docs per user, 2 GB initial total budget) across 5–10 years without depending on temporary server storage or any personal computer.

> **Why provider-only snapshots are not enough:** Neon's free/starter point-in-time recovery window is short (hours to days, not 5–10 years). True 5–10 year preservation requires **independent off-site backups** stored outside Neon/Render.

---

## 1. Practical Low-Budget Backup Architecture (~100 Users / 2 GB Target)

1. **Primary Data Store:**
   - **Database:** Neon PostgreSQL (`users`, `products`, `warranties`, `repairs`, `receipts` metadata).
   - **Documents:** Private **Neon Object Storage** bucket (`users/{userId}/products/{productId}/{uuid}.{ext}`).
2. **Independent Off-Site Backup Vault:**
   - **Cloudflare R2** (10 GB/month free storage, zero egress fees) or **Backblaze B2** (10 GB free / ~\$0.006 per GB-month beyond free tier — well under \$1/year for 2 GB!).
   - Both PostgreSQL `.dump` archives and mirrored receipt files live in this **separate cloud provider**, isolated from Neon and Render.
3. **Automated Scheduler (Included in Repo):**
   - [backup-fixtrack.yml](file:///d:/Acadamic%20Projects/Fixtrack/.github/workflows/backup-fixtrack.yml) runs automatically via GitHub Actions every day at `02:30 UTC` (`08:00 IST`), using GitHub Repository Secrets (never committed to git).
   - Manual/CLI equivalents live in [backup-fixtrack.sh](file:///d:/Acadamic%20Projects/Fixtrack/scripts/backup-fixtrack.sh) and [restore-fixtrack.sh](file:///d:/Acadamic%20Projects/Fixtrack/scripts/restore-fixtrack.sh).

---

## 2. Backup Retention Policy (GFS Schedule)

| Tier | Frequency | Where Stored | Retention | Purpose |
|---|---|---|---|---|
| **Daily** | Every day (`02:30 UTC`) | `db-daily/` in off-site bucket | 14 days (bucket lifecycle expiration) | Fast rollback from accidental edits or deletions |
| **Weekly** | Every Sunday | `db-weekly/` in off-site bucket | 12 weeks (~3 months) | Medium-term recovery checkpoints |
| **Monthly Archive** | 1st of every month | `db-monthly/` in off-site bucket | **5–10 years** (no auto-delete; optional Object Lock) | Long-term warranty & invoice compliance |
| **Document Mirror** | Daily incremental `rclone copy` | `receipts-mirror/` in off-site bucket | **5–10 years** (`copy` rather than `sync --delete`) | Prevents accidental deletion in primary bucket from wiping backups |

> **Important:** The workflow intentionally uses `rclone copy` (not `rclone sync`) to mirror `receipts-mirror/`. If a user or bug deletes a file in primary storage, the off-site copy remains recoverable until an explicit retention purge.

---

## 3. Periodic Backup Verification

Automated checks run on **every** backup job:
1. `pg_dump --format=custom` exits `0` and produces a non-empty `.dump` archive.
2. `pg_restore --list` confirms all core tables (`users`, `products`, `warranties`, `repairs`, `receipts`) exist in the archive TOC.
3. `sha256sum` generates and stores a checksum sidecar (`.sha256`).
4. `rclone copy --checksum` verifies object integrity during document mirroring.

**Quarterly Human Restore Drill (Recommended every 90 days):**
1. Provision a temporary Neon branch or empty local PostgreSQL database.
2. Run `scripts/restore-fixtrack.sh` against that test database (never production!).
3. Start FixTrack locally pointing to the restored test database and backup bucket, log in, verify product counts, and open 2–3 random receipt files end-to-end.
4. Delete the temporary test branch afterward.

---

## 4. Required GitHub Repository Secrets (for Automated Backups)

Configure these in **GitHub Repo → Settings → Secrets and variables → Actions** (never commit values into code):

- `NEON_DATABASE_URL`: Neon PostgreSQL connection string (`postgresql://user:pass@host/neondb?sslmode=require`)
- `PRIMARY_S3_ENDPOINT`, `PRIMARY_S3_REGION`, `PRIMARY_S3_BUCKET`, `PRIMARY_S3_ACCESS_KEY`, `PRIMARY_S3_SECRET_KEY`: Primary Neon Object Storage read-only (or scoped) credentials
- `BACKUP_S3_ENDPOINT`, `BACKUP_S3_REGION`, `BACKUP_S3_BUCKET`, `BACKUP_S3_ACCESS_KEY`, `BACKUP_S3_SECRET_KEY`: Independent backup bucket (Cloudflare R2 or Backblaze B2) write credentials

---

## 5. Step-by-Step Disaster Recovery Restoration Procedure

1. **Create clean target PostgreSQL database** (new Neon project/branch or PostgreSQL 16/17 instance).
2. **Download & verify the latest good `.dump` + `.sha256`** from your off-site backup bucket (`db-daily/` or `db-monthly/`).
3. **Run restore script:**
   ```bash
   export TARGET_DATABASE_URL="postgresql://user:pass@new-host/fixtrack?sslmode=require"
   export DUMP_FILE="./fixtrack-YYYY-MM-DD.dump"
   # Optional if also restoring documents to a new S3/Neon/R2 bucket:
   export RECEIPTS_BACKUP_DIR="./receipts-mirror"
   export TARGET_S3_ENDPOINT="https://..."
   export TARGET_S3_BUCKET="fixtrack-private-restored"
   export TARGET_S3_ACCESS_KEY="..."
   export TARGET_S3_SECRET_KEY="..."

   ./scripts/restore-fixtrack.sh
   ```
4. **Update Render environment variables** (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `STORAGE_*` if switched to the backup bucket), trigger a Render redeploy, and verify `GET /api/health` returns `database: "UP"`.
5. **Check storage usage** via `GET /api/admin/storage-usage` with header `X-Admin-Key: <ADMIN_MONITOR_KEY>` to confirm user counts, document counts, and byte totals match.

#!/usr/bin/env bash
set -euo pipefail

# Disaster recovery restore script for FixTrack PostgreSQL + Cloud Object Storage.
# Required env vars:
#   TARGET_DATABASE_URL   (empty target PostgreSQL database URL)
#   DUMP_FILE             (path to verified .dump file)
# Optional (if restoring receipt objects to a fresh S3/Neon/R2 bucket):
#   RECEIPTS_BACKUP_DIR, TARGET_S3_ENDPOINT, TARGET_S3_BUCKET, TARGET_S3_ACCESS_KEY, TARGET_S3_SECRET_KEY

: "${TARGET_DATABASE_URL:?Set TARGET_DATABASE_URL}"
: "${DUMP_FILE:?Set DUMP_FILE}"

if [[ -f "${DUMP_FILE}.sha256" ]]; then
  echo "[1/3] Verifying dump checksum..."
  sha256sum -c "${DUMP_FILE}.sha256"
fi

echo "[2/3] Restoring PostgreSQL database..."
pg_restore --no-owner --no-acl --clean --if-exists -d "${TARGET_DATABASE_URL}" "${DUMP_FILE}"

if [[ -n "${RECEIPTS_BACKUP_DIR:-}" && -n "${TARGET_S3_BUCKET:-}" ]]; then
  echo "[3/3] Restoring receipt objects to s3://${TARGET_S3_BUCKET}..."
  AWS_ACCESS_KEY_ID="${TARGET_S3_ACCESS_KEY:?Set TARGET_S3_ACCESS_KEY}" \
  AWS_SECRET_ACCESS_KEY="${TARGET_S3_SECRET_KEY:?Set TARGET_S3_SECRET_KEY}" \
  AWS_DEFAULT_REGION="${TARGET_S3_REGION:-us-east-1}" \
  aws s3 sync "${RECEIPTS_BACKUP_DIR}" "s3://${TARGET_S3_BUCKET}" \
    --endpoint-url "${TARGET_S3_ENDPOINT:?Set TARGET_S3_ENDPOINT}"
fi

echo "Restore complete. Verify row counts and run GET /api/health."

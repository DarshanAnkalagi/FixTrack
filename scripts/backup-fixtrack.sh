#!/usr/bin/env bash
set -euo pipefail

# Manual / cron backup script using environment variables only (never hardcode secrets).
# Required env vars:
#   NEON_DATABASE_URL, PRIMARY_S3_ENDPOINT, PRIMARY_S3_BUCKET, PRIMARY_S3_ACCESS_KEY, PRIMARY_S3_SECRET_KEY
#   BACKUP_DIR (optional, defaults to ./fixtrack-backups)

: "${NEON_DATABASE_URL:?Set NEON_DATABASE_URL}"
BACKUP_DIR="${BACKUP_DIR:-./fixtrack-backups}"
DATE_TAG="$(date -u +%Y-%m-%d_%H%M)"
mkdir -p "${BACKUP_DIR}/db" "${BACKUP_DIR}/receipts"

DUMP_PATH="${BACKUP_DIR}/db/fixtrack-${DATE_TAG}.dump"
echo "[1/3] Dumping PostgreSQL to ${DUMP_PATH}..."
pg_dump "${NEON_DATABASE_URL}" --format=custom --no-owner --no-acl -f "${DUMP_PATH}"

echo "[2/3] Verifying dump archive integrity..."
pg_restore --list "${DUMP_PATH}" > "${DUMP_PATH}.toc"
sha256sum "${DUMP_PATH}" > "${DUMP_PATH}.sha256"

if [[ -n "${PRIMARY_S3_BUCKET:-}" ]]; then
  echo "[3/3] Mirroring receipt bucket ${PRIMARY_S3_BUCKET}..."
  AWS_ACCESS_KEY_ID="${PRIMARY_S3_ACCESS_KEY:?Set PRIMARY_S3_ACCESS_KEY}" \
  AWS_SECRET_ACCESS_KEY="${PRIMARY_S3_SECRET_KEY:?Set PRIMARY_S3_SECRET_KEY}" \
  AWS_DEFAULT_REGION="${PRIMARY_S3_REGION:-us-east-1}" \
  aws s3 sync "s3://${PRIMARY_S3_BUCKET}" "${BACKUP_DIR}/receipts" \
    --endpoint-url "${PRIMARY_S3_ENDPOINT:?Set PRIMARY_S3_ENDPOINT}"
fi

echo "Backup completed and verified: ${DUMP_PATH}"

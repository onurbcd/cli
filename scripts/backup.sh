#!/bin/bash

# Backup of the database (pg_dump) and the documents (tar). Usage: ./scripts/backup.sh [destination-directory]
# Default destination: ./backups (ignored by Git). Files are created with permission 600.
# The backup does NOT include CLI_CRYPTO_KEY: keep the .env somewhere else safe,
# otherwise the secrets cannot be decrypted.

set -euo pipefail

CONTAINER_NAME="postgres-cli"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
ENV_FILE="$ROOT_DIR/.env"
DEST="${1:-$ROOT_DIR/backups}"

# Reads a single KEY from .env without sourcing it (values may contain shell metacharacters).
read_env() {
    local value
    value="$(grep -E "^${1}=" "${ENV_FILE}" 2>/dev/null | tail -n 1 | cut -d= -f2-)" || true
    printf '%s' "${value}"
}

POSTGRES_USER="${CLI_DB_USERNAME:-$(read_env CLI_DB_USERNAME)}"
STORAGE_PATH="${CLI_STORAGE_PATH:-$(read_env CLI_STORAGE_PATH)}"
if [ -z "${POSTGRES_USER}" ] || [ -z "${STORAGE_PATH}" ]; then
    echo "❌ CLI_DB_USERNAME and CLI_STORAGE_PATH must be set in the environment or in .env."
    exit 1
fi
if [ ! -d "${STORAGE_PATH}" ]; then
    echo "❌ Storage directory not found: ${STORAGE_PATH}"
    exit 1
fi

umask 077
mkdir -p "${DEST}"
STAMP="$(date +%Y%m%d-%H%M%S)"
DB_FILE="${DEST}/cli-db-${STAMP}.dump"
STORAGE_FILE="${DEST}/cli-storage-${STAMP}.tar.gz"

echo "🗄️  Dumping database to ${DB_FILE}..."
docker exec "${CONTAINER_NAME}" pg_dump -U "${POSTGRES_USER}" -d cli --format=custom > "${DB_FILE}"

echo "📁 Archiving documents to ${STORAGE_FILE}..."
tar -czf "${STORAGE_FILE}" -C "${STORAGE_PATH}" .

echo "✅ Backup done. Restore: docker exec -i ${CONTAINER_NAME} pg_restore -U ${POSTGRES_USER} -d cli --clean --if-exists < ${DB_FILE}"

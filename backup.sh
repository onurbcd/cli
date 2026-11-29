#!/bin/bash

# Backup do banco (pg_dump) e dos documentos (tar). Uso: ./backup.sh [diretorio-destino]
# Destino padrao: ./backups (ignorado pelo Git). Os arquivos sao criados com permissao 600.
# O backup NAO inclui CLI_CRYPTO_KEY: guarde o .env em outro lugar seguro, senao os segredos nao podem ser decifrados.

set -euo pipefail

CONTAINER_NAME="postgres-cli"
ENV_FILE="$(dirname "$0")/.env"
DEST="${1:-$(dirname "$0")/backups}"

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

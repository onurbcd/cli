#!/bin/bash

# Script to reset the PostgreSQL container
# Usage: ./scripts/reset-db.sh [--persist [--wipe]] [--yes]
#   (no flags)        dev: no volume; ALL data is lost on every run (the container and its
#                     anonymous data volume are removed).
#   --persist         prod: data in a named volume; the container is recreated and the data survives.
#                     Note: the database user/password only apply when the volume is first created.
#   --persist --wipe  also deletes the named volume (total data loss).
#   --yes             skip the confirmation prompt shown before data is destroyed.
#
# Overridable for tests (never point these at the real container/volume):
#   CLI_DB_CONTAINER, CLI_DB_VOLUME, CLI_DB_PORT

set -e

CONTAINER_NAME="${CLI_DB_CONTAINER:-postgres-cli}"
NETWORK_NAME="cli-network"
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
ENV_FILE="$ROOT_DIR/.env"

# Reads a single KEY from .env without sourcing it (values may contain shell metacharacters).
read_env() {
    local value
    value="$(grep -E "^${1}=" "${ENV_FILE}" 2>/dev/null | tail -n 1 | cut -d= -f2-)" || true
    printf '%s' "${value}"
}

POSTGRES_USER="${CLI_DB_USERNAME:-$(read_env CLI_DB_USERNAME)}"
POSTGRES_PASSWORD="${CLI_DB_PASSWORD:-$(read_env CLI_DB_PASSWORD)}"
if [ -z "${POSTGRES_USER}" ] || [ -z "${POSTGRES_PASSWORD}" ]; then
    echo "❌ CLI_DB_USERNAME and CLI_DB_PASSWORD must be set in the environment or in .env (see .env.example)."
    exit 1
fi
PERSIST=false
WIPE=false
ASSUME_YES=false
for arg in "$@"; do
    case "${arg}" in
        --persist) PERSIST=true ;;
        --wipe) WIPE=true ;;
        --yes) ASSUME_YES=true ;;
        *) echo "❌ Unknown option: ${arg} (use --persist, --wipe and/or --yes)."; exit 1 ;;
    esac
done
if [ "${WIPE}" = true ] && [ "${PERSIST}" = false ]; then
    echo "❌ --wipe only makes sense with --persist."
    exit 1
fi
VOLUME_NAME="${CLI_DB_VOLUME:-postgres-cli-data}"
POSTGRES_DB="cli"
POSTGRES_PORT="${CLI_DB_PORT:-5432}"
POSTGRES_VERSION="17"

echo "=========================================="
echo "🔄 Reset PostgreSQL Container"
echo "=========================================="
echo ""

CONTAINER_EXISTS=false
if docker ps -a --format '{{.Names}}' | grep -q "^${CONTAINER_NAME}$"; then
    CONTAINER_EXISTS=true
fi

echo "⚠️  Impact on data:"
if [ "${PERSIST}" = false ]; then
    echo "   - Dev mode: the container '${CONTAINER_NAME}' and its anonymous data volume are removed."
    echo "     ALL data in the database is lost."
    echo "   - A named volume such as '${VOLUME_NAME}' is NOT touched."
elif [ "${WIPE}" = true ]; then
    echo "   - Persistent mode with --wipe: the container AND the volume '${VOLUME_NAME}' are removed."
    echo "     ALL data in the database is lost."
else
    echo "   - Persistent mode: the container is recreated; data in '${VOLUME_NAME}' is kept."
    echo "     The user/password only apply when the volume is first created."
fi
echo ""

# Ask for confirmation only when data will actually be destroyed
DESTRUCTIVE=false
if [ "${PERSIST}" = false ] && [ "${CONTAINER_EXISTS}" = true ]; then
    DESTRUCTIVE=true
fi
if [ "${WIPE}" = true ]; then
    DESTRUCTIVE=true
fi
if [ "${DESTRUCTIVE}" = true ] && [ "${ASSUME_YES}" = false ]; then
    if [ ! -t 0 ]; then
        echo "❌ Data would be destroyed and there is no terminal to confirm. Re-run with --yes."
        exit 1
    fi
    read -r -p "Continue and destroy this data? [y/N] " answer
    case "${answer}" in
        y|Y|yes|YES) ;;
        *) echo "Aborted."; exit 1 ;;
    esac
    echo ""
fi

# Remove the existing container, if any
if [ "${CONTAINER_EXISTS}" = true ]; then
    echo "📦 Container '${CONTAINER_NAME}' found."

    # Stop the container if it is running
    if docker ps --format '{{.Names}}' | grep -q "^${CONTAINER_NAME}$"; then
        echo "⏹️  Stopping container..."
        docker stop "${CONTAINER_NAME}"
    fi

    # Remove the container
    # -v also removes the anonymous volume created by the image (no orphans); named volumes are kept
    echo "🗑️  Removing container..."
    docker rm -v "${CONTAINER_NAME}"
    echo "✅ Container removed successfully!"
else
    echo "ℹ️  Container '${CONTAINER_NAME}' does not exist."
fi

if [ "${PERSIST}" = true ] && [ "${WIPE}" = true ]; then
    echo "🧨 Removing volume '${VOLUME_NAME}' (all data will be lost)..."
    docker volume rm "${VOLUME_NAME}" 2>/dev/null || echo "ℹ️  Volume '${VOLUME_NAME}' does not exist."
fi

VOLUME_ARGS=()
if [ "${PERSIST}" = true ]; then
    VOLUME_ARGS=(-v "${VOLUME_NAME}:/var/lib/postgresql/data")
    echo "💾 Persistent mode: data in volume '${VOLUME_NAME}'."
else
    echo "🧹 Dev mode: no volume, data is disposable."
fi

echo ""
echo "🌐 Checking Docker network..."
if docker network ls --format '{{.Name}}' | grep -q "^${NETWORK_NAME}$"; then
    echo "✅ Network '${NETWORK_NAME}' already exists."
else
    echo "📡 Creating network '${NETWORK_NAME}'..."
    docker network create "${NETWORK_NAME}"
    echo "✅ Network created successfully!"
fi

echo ""
echo "🚀 Creating new container..."
docker run --name "${CONTAINER_NAME}" -d \
    --network "${NETWORK_NAME}" \
    -p "127.0.0.1:${POSTGRES_PORT}:5432" \
    "${VOLUME_ARGS[@]}" \
    -e POSTGRES_USER="${POSTGRES_USER}" \
    -e POSTGRES_PASSWORD="${POSTGRES_PASSWORD}" \
    -e POSTGRES_DB="${POSTGRES_DB}" \
    "postgres:${POSTGRES_VERSION}"

echo ""
echo "⏳ Waiting for PostgreSQL to accept connections..."
READY=false
for _ in $(seq 1 30); do
    if docker exec "${CONTAINER_NAME}" pg_isready -q -U "${POSTGRES_USER}" -d "${POSTGRES_DB}" 2>/dev/null; then
        READY=true
        break
    fi
    sleep 1
done

if [ "${READY}" = true ]; then
    echo ""
    echo "=========================================="
    echo "✅ PostgreSQL reset successfully!"
    echo "=========================================="
    echo ""
    echo "📋 Connection information:"
    echo "   Host: localhost (or ${CONTAINER_NAME} via Docker network)"
    echo "   Port: ${POSTGRES_PORT}"
    echo "   Database: ${POSTGRES_DB}"
    echo "   User: ${POSTGRES_USER}"
    echo "   Network: ${NETWORK_NAME}"
    echo ""
else
    echo ""
    echo "❌ PostgreSQL did not become ready within 30 seconds (check: docker logs ${CONTAINER_NAME})."
    exit 1
fi

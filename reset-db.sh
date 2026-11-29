#!/bin/bash

# Script to reset the PostgreSQL container
# Usage: ./reset-db.sh [--persist [--wipe]]
#   (sem flags)       dev: no volume; ALL data is lost on every run.
#   --persist         prod: data in a named volume; the container is recreated and the data survives.
#                     Note: the database user/password only apply when the volume is first created.
#   --persist --wipe  also deletes the volume (total data loss).

set -e

CONTAINER_NAME="postgres-cli"
NETWORK_NAME="cli-network"
ENV_FILE="$(dirname "$0")/.env"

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
for arg in "$@"; do
    case "${arg}" in
        --persist) PERSIST=true ;;
        --wipe) WIPE=true ;;
        *) echo "❌ Unknown option: ${arg} (use --persist and/or --wipe)."; exit 1 ;;
    esac
done
if [ "${WIPE}" = true ] && [ "${PERSIST}" = false ]; then
    echo "❌ --wipe only makes sense with --persist."
    exit 1
fi
VOLUME_NAME="postgres-cli-data"
POSTGRES_DB="cli"
POSTGRES_PORT="5432"
POSTGRES_VERSION="17"

echo "=========================================="
echo "🔄 Reset PostgreSQL Container"
echo "=========================================="
echo ""

# Check whether the container exists and is running
if docker ps -a --format '{{.Names}}' | grep -q "^${CONTAINER_NAME}$"; then
    echo "📦 Container '${CONTAINER_NAME}' found."

    # Stop the container if it is running
    if docker ps --format '{{.Names}}' | grep -q "^${CONTAINER_NAME}$"; then
        echo "⏹️  Stopping container..."
        docker stop "${CONTAINER_NAME}"
    fi

    # Remove the container
    echo "🗑️  Removing container..."
    docker rm "${CONTAINER_NAME}"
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
echo "⏳ Waiting for PostgreSQL to start..."
sleep 3

# Check whether the container is running
if docker ps --format '{{.Names}}' | grep -q "^${CONTAINER_NAME}$"; then
    echo ""
    echo "=========================================="
    echo "✅ PostgreSQL reset successfully!"
    echo "=========================================="
    echo ""
    echo "📋 Connection information:"
    echo "   Host: localhost (ou ${CONTAINER_NAME} via Docker network)"
    echo "   Port: ${POSTGRES_PORT}"
    echo "   Database: ${POSTGRES_DB}"
    echo "   User: ${POSTGRES_USER}"
    echo "   Network: ${NETWORK_NAME}"
    echo ""
else
    echo ""
    echo "❌ Error creating the container!"
    exit 1
fi

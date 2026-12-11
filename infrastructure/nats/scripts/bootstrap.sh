#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
NATS_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"

NATS_URL="${NATS_URL:-nats://127.0.0.1:4222}"
NATS_MONITOR_URL="${NATS_MONITOR_URL:-http://127.0.0.1:8222}"

STREAM_NAME="TELEMETRY"
CONSUMER_NAME="TELEMETRY_PROCESSOR"

echo "Project SITUATION - NATS Bootstrap"
echo "=================================="
echo "NATS server: configured endpoint"

# Verify required tools.
for tool in nats curl; do
    if ! command -v "${tool}" >/dev/null 2>&1; then
        echo "ERROR: Required tool not found: ${tool}" >&2
        exit 1
    fi
done

# Wait for JetStream to become available.
echo "Waiting for JetStream..."

READY=false

for ((attempt=1; attempt<=30; attempt++)); do
    if curl -fsS --max-time 2 \
        "${NATS_MONITOR_URL}/healthz?js-enabled-only=true" \
        >/dev/null 2>&1; then
        READY=true
        break
    fi

    sleep 1
done

if [[ "${READY}" != "true" ]]; then
    echo "ERROR: JetStream is not available." >&2
    exit 1
fi

echo "JetStream is ready."

# Verify NATS client connectivity.
nats --server "${NATS_URL}" account info >/dev/null

# Create stream if it does not exist.
if nats --server "${NATS_URL}" \
    stream info "${STREAM_NAME}" >/dev/null 2>&1; then

    echo "Stream ${STREAM_NAME} already exists."
else
    echo "Creating stream ${STREAM_NAME}..."

    nats --server "${NATS_URL}" stream add \
        --config "${NATS_DIR}/streams/telemetry.json"
fi

# Create consumer if it does not exist.
if nats --server "${NATS_URL}" \
    consumer info "${STREAM_NAME}" "${CONSUMER_NAME}" \
    >/dev/null 2>&1; then

    echo "Consumer ${CONSUMER_NAME} already exists."
else
    echo "Creating consumer ${CONSUMER_NAME}..."

    nats --server "${NATS_URL}" consumer add \
        "${STREAM_NAME}" "${CONSUMER_NAME}" \
        --config "${NATS_DIR}/consumers/telemetry-processor.json"
fi

echo
echo "Verifying messaging infrastructure..."

nats --server "${NATS_URL}" stream info "${STREAM_NAME}"
nats --server "${NATS_URL}" consumer info \
    "${STREAM_NAME}" "${CONSUMER_NAME}"

echo
echo "NATS bootstrap completed successfully."

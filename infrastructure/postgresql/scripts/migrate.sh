#!/usr/bin/env bash

# Project SITUATION
# Execute versioned database migrations using Flyway.
# PostgreSQL and database bootstrap must already be ready.

set -euo pipefail
set +x

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
INFRA_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"

ENV_FILE="${SITUATION_DB_ENV_FILE:-$INFRA_DIR/.env}"
ACTION="${1:-migrate}"

if [[ "$#" -gt 1 ]]; then
    echo "Usage: $0 [migrate|validate|info]" >&2
    exit 1
fi

case "$ACTION" in
    migrate|validate|info)
        ;;
    *)
        echo "ERROR: Unsupported migration command." >&2
        echo "Allowed commands: migrate, validate, info" >&2
        exit 1
        ;;
esac

command -v docker >/dev/null
command -v python3 >/dev/null

echo "=== Database migration preflight ==="

python3 - "$ENV_FILE" <<'PYTHON'
from pathlib import Path
import re
import stat
import sys

path = Path(sys.argv[1])

def fail(message):
    sys.exit(f"ERROR: {message}")

if not path.is_file() or path.is_symlink():
    fail("Invalid credential file.")

if stat.S_IMODE(path.stat().st_mode) != 0o600:
    fail("Credential file permissions must be 0600.")

content = path.read_text()

keys = (
    "SITUATION_DB_PASSWORD",
    "SITUATION_DB_MIGRATOR_PASSWORD",
    "SITUATION_DB_TELEMETRY_PASSWORD",
)

values = []

for key in keys:
    matches = re.findall(
        rf"^{key}=(.*)$", content, re.MULTILINE
    )

    if len(matches) != 1:
        fail(f"Missing or duplicate variable: {key}")

    if not re.fullmatch(r"[0-9a-f]{64}", matches[0]):
        fail(f"Invalid credential format: {key}")

    values.append(matches[0])

if len(set(values)) != len(keys):
    fail("Database credentials must be distinct.")

print("PASS: Credential configuration")
PYTHON

# Prevent shell environment values from overriding
# the selected credential file.

unset SITUATION_DB_PASSWORD
unset SITUATION_DB_MIGRATOR_PASSWORD
unset SITUATION_DB_TELEMETRY_PASSWORD
unset COMPOSE_PROFILES
unset COMPOSE_FILE
unset COMPOSE_PROJECT_NAME
unset COMPOSE_ENV_FILES

COMPOSE=(
    docker compose
    --project-name project-situation
    --env-file "$ENV_FILE"
    -f "$INFRA_DIR/docker-compose.yml"
    --profile database
    --profile migration
)

DB_CONTAINER="$("${COMPOSE[@]}" ps -q postgresql)"

if [[ -z "$DB_CONTAINER" ]]; then
    echo "ERROR: PostgreSQL container not running." >&2
    exit 1
fi

HEALTH="$(docker inspect \
    --format '{{.State.Health.Status}}' \
    "$DB_CONTAINER")"

if [[ "$HEALTH" != "healthy" ]]; then
    echo "ERROR: PostgreSQL is not healthy." >&2
    exit 1
fi

echo "PASS: PostgreSQL healthy"

echo
echo "=== Flyway $ACTION ==="

"${COMPOSE[@]}" run \
    --rm \
    --no-deps \
    -T \
    flyway "$ACTION"

echo
echo "PASS: Flyway $ACTION"

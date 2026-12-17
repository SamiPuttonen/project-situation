#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
INFRA_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"
COMPOSE_FILE="$INFRA_DIR/docker-compose.yml"

command -v docker >/dev/null
command -v python3 >/dev/null

docker compose version >/dev/null
docker info >/dev/null

umask 077

TEMP_DIR="$(mktemp -d)"

RUN_ID="$(python3 -c 'import secrets; print(secrets.token_hex(8))')"

PROJECT="situation-pg-verify-$RUN_ID"
CONTAINER="$PROJECT"
VOLUME="${PROJECT}_postgresql-data"
NETWORK="${PROJECT}_situation-network"

OVERRIDE="$TEMP_DIR/compose.override.yml"
ENV_FILE="$TEMP_DIR/test.env"

OWN_RESOURCES=0

compose() {
    docker compose \
        --env-file "$ENV_FILE" \
        -p "$PROJECT" \
        -f "$COMPOSE_FILE" \
        -f "$OVERRIDE" \
        --profile database \
        "$@"
}

cleanup() {
    local result=$?

    trap - EXIT
    set +e

    echo
    echo "=== Clean up verification resources ==="

    if [ "$OWN_RESOURCES" -eq 1 ]; then
        if [ "$result" -ne 0 ]; then
            docker logs --tail 50 "$CONTAINER" 2>/dev/null
        fi

        if ! compose down --volumes; then
            echo "FAIL: Compose cleanup"
            result=1
        fi

        if docker container inspect "$CONTAINER" \
            >/dev/null 2>&1; then
            echo "FAIL: Test container remains"
            result=1
        fi

        if docker volume inspect "$VOLUME" \
            >/dev/null 2>&1; then
            echo "FAIL: Test volume remains"
            result=1
        fi

        if docker network inspect "$NETWORK" \
            >/dev/null 2>&1; then
            echo "FAIL: Test network remains"
            result=1
        fi
    fi

    if ! rm -rf "$TEMP_DIR"; then
        echo "FAIL: Temporary directory cleanup"
        result=1
    fi

    if [ "$result" -eq 0 ]; then
        echo "PASS: Verification resources removed"
        echo
        echo "PASS: PostgreSQL infrastructure verification"
    else
        echo
        echo "FAIL: PostgreSQL infrastructure verification"
    fi

    exit "$result"
}

trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

echo "=== Verify isolated resource names ==="

if docker container inspect "$CONTAINER" \
    >/dev/null 2>&1; then
    echo "FAIL: Container name collision"
    exit 1
fi

if docker volume inspect "$VOLUME" \
    >/dev/null 2>&1; then
    echo "FAIL: Volume name collision"
    exit 1
fi

if docker network inspect "$NETWORK" \
    >/dev/null 2>&1; then
    echo "FAIL: Network name collision"
    exit 1
fi

echo "Test project: $PROJECT"
echo "PASS: Isolated resource names"

echo
echo "=== Generate isolated configuration ==="

unset SITUATION_DB_PASSWORD

python3 - "$ENV_FILE" <<'PY'
import secrets
import sys
from pathlib import Path

Path(sys.argv[1]).write_text(
    "SITUATION_DB_PASSWORD=" + secrets.token_hex(32) + "\n"
)
PY

cat > "$OVERRIDE" <<YAML
services:
  postgresql:
    container_name: $CONTAINER

    environment:
      POSTGRES_DB: situation_verification
      POSTGRES_USER: situation_verification_admin

    ports: !reset []

    restart: "no"
YAML

compose config --format json > "$TEMP_DIR/config.json"

python3 - "$TEMP_DIR/config.json" "$PROJECT" <<'PY'
import json
import re
import sys

with open(sys.argv[1]) as file:
    config = json.load(file)

project = sys.argv[2]
service = config["services"]["postgresql"]

assert config["name"] == project
assert service["container_name"] == project
assert not service.get("ports")
assert service["restart"] == "no"

environment = service["environment"]

assert environment["POSTGRES_DB"] == \
    "situation_verification"

assert environment["POSTGRES_USER"] == \
    "situation_verification_admin"

assert re.fullmatch(
    r"[0-9a-f]{64}",
    environment["POSTGRES_PASSWORD"]
)

assert config["volumes"]["postgresql-data"]["name"] == \
    project + "_postgresql-data"

assert config["networks"]["situation-network"]["name"] == \
    project + "_situation-network"

print("PASS: Isolated Compose configuration")
PY

rm "$TEMP_DIR/config.json"

OWN_RESOURCES=1

verify_missing_password() {
    local phase="$1"
    local status=""
    local exit_code=""
    local logs=""
    local i

    echo
    echo "=== Verify missing password: $phase ==="

    SITUATION_DB_PASSWORD="" compose up -d \
        --no-deps postgresql

    for ((i=0; i<30; i++)); do
        status="$(docker inspect \
            --format '{{.State.Status}}' "$CONTAINER")"

        if [ "$status" = "exited" ]; then
            break
        fi

        sleep 1
    done

    exit_code="$(docker inspect \
        --format '{{.State.ExitCode}}' "$CONTAINER")"

    test "$status" = "exited"
    test "$exit_code" = "1"

    logs="$(docker logs "$CONTAINER" 2>&1)"

    printf '%s\n' "$logs" |
        grep -Fq "ERROR: SITUATION_DB_PASSWORD must be configured."

    compose rm -f postgresql

    docker volume inspect "$VOLUME" >/dev/null

    echo "PASS: Missing password rejected ($phase)"
    echo "PASS: Verification volume retained"
}

verify_missing_password "uninitialized database"

echo
echo "=== Start isolated PostgreSQL ==="

compose up -d --no-deps --wait --wait-timeout 120 postgresql

db_query() {
    docker exec "$CONTAINER" sh -ec '
        export PGPASSWORD="$POSTGRES_PASSWORD"

        exec psql \
            -X \
            -h 127.0.0.1 \
            -U "$POSTGRES_USER" \
            -d "$POSTGRES_DB" \
            -w \
            -v ON_ERROR_STOP=1 \
            -At \
            -c "$1"
    ' sh "$1"
}

echo
echo "=== Verify database health and connectivity ==="

test "$(docker inspect \
    --format '{{.State.Health.Status}}' \
    "$CONTAINER")" = "healthy"

test "$(db_query 'SELECT 1;')" = "1"

test "$(db_query 'SELECT current_database();')" = \
    "situation_verification"

test "$(db_query 'SELECT current_user;')" = \
    "situation_verification_admin"

echo "PASS: Database health and authenticated connectivity"

echo
echo "=== Verify database versions ==="

PG_VERSION="$(db_query 'SHOW server_version;')"

POSTGIS_VERSION="$(db_query "
    SELECT extversion
    FROM pg_extension
    WHERE extname = 'postgis';
")"

echo "PostgreSQL: $PG_VERSION"
echo "PostGIS: $POSTGIS_VERSION"

case "$PG_VERSION" in
    18.*) ;;
    *) echo "FAIL: Unexpected PostgreSQL version"; exit 1 ;;
esac

case "$POSTGIS_VERSION" in
    3.7.*) ;;
    *) echo "FAIL: Unexpected PostGIS version"; exit 1 ;;
esac

echo "PASS: Database versions"

echo
echo "=== Verify database configuration ==="

test "$(db_query 'SHOW server_encoding;')" = "UTF8"
test "$(db_query 'SHOW timezone;')" = "UTC"
test "$(db_query 'SHOW password_encryption;')" = "scram-sha-256"

echo "PASS: Database configuration"

echo
echo "=== Verify invalid credentials ==="

if AUTH_RESULT="$(docker exec "$CONTAINER" sh -ec '
    export PGPASSWORD="invalid-verification-password"
    export LC_ALL=C

    exec psql \
        -X \
        -h 127.0.0.1 \
        -U "$POSTGRES_USER" \
        -d "$POSTGRES_DB" \
        -w \
        -At \
        -c "SELECT 1;"
' 2>&1)"; then
    echo "FAIL: Invalid credentials accepted"
    exit 1
fi

printf '%s\n' "$AUTH_RESULT" |
    grep -q 'password authentication failed'

echo "PASS: Invalid credentials rejected"

echo
echo "=== Verify spatial functionality ==="

test "$(db_query "
    SELECT ST_SRID(
        ST_SetSRID(ST_MakePoint(25.7473, 62.2426), 4326)
    );
")" = "4326"

test "$(db_query "
    SELECT ST_Distance(
        ST_SetSRID(
            ST_MakePoint(25.7473, 62.2426), 4326
        )::geography,
        ST_SetSRID(
            ST_MakePoint(23.7610, 61.4978), 4326
        )::geography
    ) BETWEEN 130000 AND 140000;
")" = "t"

echo "PASS: PostGIS spatial functionality"

echo
echo "=== Write persistent verification data ==="

db_query "
    CREATE SCHEMA infrastructure_verification;

    CREATE TABLE infrastructure_verification.probe (
        id text PRIMARY KEY,
        payload text NOT NULL,
        position geometry(Point, 4326) NOT NULL
    );

    INSERT INTO infrastructure_verification.probe
        (id, payload, position)
    VALUES (
        '$RUN_ID',
        'persistent-verification-data',
        ST_SetSRID(ST_MakePoint(25.7473, 62.2426), 4326)
    );
"

read_probe() {
    db_query "
        SELECT
            id || '|' ||
            payload || '|' ||
            ST_AsEWKT(position)
        FROM infrastructure_verification.probe;
    "
}

EXPECTED="$RUN_ID|persistent-verification-data|SRID=4326;POINT(25.7473 62.2426)"

BEFORE="$(read_probe)"

test "$BEFORE" = "$EXPECTED"

CONTAINER_BEFORE="$(docker inspect \
    --format '{{.Id}}' "$CONTAINER")"

echo "PASS: Verification data committed"

echo
echo "=== Remove database container ==="

compose stop postgresql
compose rm -f postgresql

if docker container inspect "$CONTAINER" \
    >/dev/null 2>&1; then
    echo "FAIL: Original container still exists"
    exit 1
fi

docker volume inspect "$VOLUME" >/dev/null

echo "PASS: Original container removed"
echo "PASS: Persistent volume retained"

verify_missing_password "initialized database"

echo
echo "=== Recreate database container ==="

compose up -d --no-deps --wait --wait-timeout 120 postgresql

CONTAINER_AFTER="$(docker inspect \
    --format '{{.Id}}' "$CONTAINER")"

test "$CONTAINER_BEFORE" != "$CONTAINER_AFTER"

echo "PASS: New database container created"

echo
echo "=== Verify persistent data ==="

AFTER="$(read_probe)"

test "$AFTER" = "$EXPECTED"
test "$AFTER" = "$BEFORE"

test "$(db_query "
    SELECT count(*)
    FROM infrastructure_verification.probe;
")" = "1"

echo "PASS: Relational data preserved"
echo "PASS: Geographic data preserved"
echo "PASS: Data survives container recreation"

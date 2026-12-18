#!/usr/bin/env bash

# Project SITUATION
# Isolated database migration verification.
# Never modifies the development database.

set -euo pipefail
set +x
umask 077

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
INFRA_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"

BOOTSTRAP="$SCRIPT_DIR/bootstrap.sh"
MIGRATIONS="$INFRA_DIR/postgresql/migrations"

PG_IMAGE="postgis/postgis:18-3.7@sha256:7ef5be7f9886f2e5d47862ab9beb1f69e773e72d0148efaf77354784ed532142"

FW_IMAGE="redgate/flyway:13.15.0@sha256:37b590d7315f27bc12899ce2ff5f60a118162277ae61194f888b22c6e5928cce"

command -v docker >/dev/null
command -v python3 >/dev/null

RUN_ID="$(python3 -c 'import secrets; print(secrets.token_hex(8))')"

CONTAINER="situation-migration-verify-$RUN_ID"
VOLUME="$CONTAINER-data"
NETWORK="$CONTAINER-net"

TMP_DIR=""
CONTAINER_CREATED=0
VOLUME_CREATED=0
NETWORK_CREATED=0

cleanup() {
    local rc=$?
    local failed=0

    trap - EXIT
    set +e

    echo
    echo "=== Cleanup ==="

    if [[ "$CONTAINER_CREATED" == 1 ]]; then
        docker rm -f "$CONTAINER" || failed=1
    fi

    if [[ "$VOLUME_CREATED" == 1 ]]; then
        docker volume rm "$VOLUME" || failed=1
    fi

    if [[ "$NETWORK_CREATED" == 1 ]]; then
        docker network rm "$NETWORK" || failed=1
    fi

    if [[ -n "$TMP_DIR" ]]; then
        rm -rf "$TMP_DIR" || failed=1
    fi

    if [[ "$failed" == 0 ]]; then
        echo "PASS: Temporary resources removed"
    else
        echo "FAIL: Cleanup incomplete"
        rc=1
    fi

    exit "$rc"
}

trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

development_snapshot() {
    local ids
    local id

    ids="$(docker ps -aq \
        --filter 'name=^/situation-postgresql$' \
        --filter 'name=^/situation-nats$')"

    for id in $ids; do
        docker inspect \
            --format '{{.Id}} {{.Name}} {{.State.StartedAt}}' \
            "$id" || return 1
    done
}

DEV_BEFORE="$(development_snapshot | sort)"

echo "=== Migration verification preflight ==="

[[ -x "$BOOTSTRAP" ]]
[[ -s "$MIGRATIONS/V1__initial_operational_schema.sql" ]]

docker info >/dev/null

echo "PASS: Verification prerequisites"

TMP_DIR="$(mktemp -d)"

python3 - "$TMP_DIR" "$CONTAINER" <<'PYTHON'
from pathlib import Path
import secrets
import sys

directory = Path(sys.argv[1])
container = sys.argv[2]

admin = secrets.token_hex(32)
migrator = secrets.token_hex(32)
telemetry = secrets.token_hex(32)

(directory / "bootstrap.env").write_text(
    f"SITUATION_DB_PASSWORD={admin}\n"
    f"SITUATION_DB_MIGRATOR_PASSWORD={migrator}\n"
    f"SITUATION_DB_TELEMETRY_PASSWORD={telemetry}\n"
)

(directory / "postgresql.env").write_text(
    "POSTGRES_DB=situation\n"
    "POSTGRES_USER=situation_admin\n"
    f"POSTGRES_PASSWORD={admin}\n"
    "POSTGRES_INITDB_ARGS=--encoding=UTF8 --auth-host=scram-sha-256\n"
    "TZ=UTC\n"
)

(directory / "flyway.env").write_text(
    f"FLYWAY_URL=jdbc:postgresql://{container}:5432/situation\n"
    "FLYWAY_USER=situation_migrator\n"
    f"FLYWAY_PASSWORD={migrator}\n"
    "FLYWAY_LOCATIONS=filesystem:/flyway/sql\n"
    "FLYWAY_DEFAULT_SCHEMA=migration\n"
    "FLYWAY_SCHEMAS=migration,telemetry\n"
    "FLYWAY_CREATE_SCHEMAS=false\n"
    "FLYWAY_CLEAN_DISABLED=true\n"
    "FLYWAY_BASELINE_ON_MIGRATE=false\n"
    "FLYWAY_VALIDATE_ON_MIGRATE=true\n"
)

print("PASS: Isolated test configuration")
PYTHON

create_database_container() {
    docker create \
        --name "$CONTAINER" \
        --network "$NETWORK" \
        --env-file "$TMP_DIR/postgresql.env" \
        --mount "type=volume,source=$VOLUME,target=/var/lib/postgresql" \
        --memory 1g \
        --cpus 2 \
        --shm-size 128m \
        "$PG_IMAGE" \
        postgres \
        -c timezone=UTC \
        -c password_encryption=scram-sha-256 \
        >/dev/null

    CONTAINER_CREATED=1

    docker start "$CONTAINER" >/dev/null
}

wait_for_database() {
    local attempt

    for attempt in $(seq 1 60); do
        if docker exec "$CONTAINER" \
            pg_isready -h 127.0.0.1 \
            -U situation_admin -d situation \
            >/dev/null 2>&1; then
            echo "PASS: PostgreSQL ready"
            return 0
        fi

        sleep 2
    done

    echo "FAIL: PostgreSQL readiness timeout" >&2
    return 1
}

run_bootstrap() {
    SITUATION_DB_CONTAINER="$CONTAINER" \
    SITUATION_DB_ENV_FILE="$TMP_DIR/bootstrap.env" \
        "$BOOTSTRAP"
}

run_flyway() {
    docker run --rm \
        --network "$NETWORK" \
        --user 10001:10001 \
        --cap-drop ALL \
        --security-opt no-new-privileges:true \
        --env-file "$TMP_DIR/flyway.env" \
        --env HOME=/tmp \
        --mount "type=bind,source=$MIGRATIONS,target=/flyway/sql,readonly" \
        --memory 1g \
        --cpus 2 \
        "$FW_IMAGE" "$@"
}

admin_query() {
    docker exec -i "$CONTAINER" sh -ec '
        export PGPASSWORD="$POSTGRES_PASSWORD"

        exec psql -X -Atq \
            -h 127.0.0.1 \
            -U situation_admin \
            -d situation \
            -v ON_ERROR_STOP=1 \
            -P pager=off \
            "$@"
    ' -- "$@"
}

echo
echo "=== Start isolated database infrastructure ==="

docker network create --internal "$NETWORK" >/dev/null
NETWORK_CREATED=1

docker volume create "$VOLUME" >/dev/null
VOLUME_CREATED=1

create_database_container
wait_for_database

echo
echo "=== MV-01: Bootstrap and credentials ==="

run_bootstrap >"$TMP_DIR/bootstrap-initial.log" 2>&1
run_bootstrap >"$TMP_DIR/bootstrap-repeated.log" 2>&1

echo "PASS: Initial and repeated bootstrap"

capture_verifier_fingerprints() {
    admin_query -c "
        SELECT rolname, md5(rolpassword)
        FROM pg_authid
        WHERE rolname IN (
            'situation_migrator',
            'situation_telemetry'
        )
        ORDER BY rolname;
    "
}

[[ "$(admin_query -c "
    SELECT count(*)
    FROM pg_authid
    WHERE rolname IN (
        'situation_migrator',
        'situation_telemetry'
    )
    AND rolpassword LIKE 'SCRAM-SHA-256\$4096:%'
    AND rolcanlogin
    AND NOT rolsuper
    AND NOT rolcreatedb
    AND NOT rolcreaterole
    AND NOT rolinherit
    AND NOT rolreplication
    AND NOT rolbypassrls;
")" == 2 ]]

echo "PASS: SCRAM credentials and restricted role attributes"

VERIFIERS_BEFORE="$(capture_verifier_fingerprints)"

python3 - "$TMP_DIR" <<'SECURITY_PYTHON'
from pathlib import Path
import secrets
import sys

directory = Path(sys.argv[1])

values = dict(
    line.split("=", 1)
    for line in (
        directory / "bootstrap.env"
    ).read_text().splitlines()
)

keys = {
    "admin": "SITUATION_DB_PASSWORD",
    "migrator": "SITUATION_DB_MIGRATOR_PASSWORD",
    "telemetry": "SITUATION_DB_TELEMETRY_PASSWORD",
}

for role, key in keys.items():
    modified = values.copy()
    modified[key] = secrets.token_hex(32)

    (directory / f"wrong-{role}.env").write_text(
        "".join(
            f"{name}={value}\n"
            for name, value in modified.items()
        )
    )
SECURITY_PYTHON

for role in admin migrator telemetry; do
    if SITUATION_DB_CONTAINER="$CONTAINER" \
        SITUATION_DB_ENV_FILE="$TMP_DIR/wrong-$role.env" \
        "$BOOTSTRAP" \
        >"$TMP_DIR/wrong-$role.log" 2>&1; then

        echo "FAIL: Invalid $role credential accepted"
        exit 1
    fi

    case "$role" in
        admin)
            grep -Fq "password authentication failed" \
                "$TMP_DIR/wrong-$role.log"
            ;;
        migrator|telemetry)
            grep -Fq \
                "ERROR: Authentication failed for situation_$role." \
                "$TMP_DIR/wrong-$role.log"
            ;;
    esac

    echo "PASS: Invalid $role credential rejected"
done

run_bootstrap >"$TMP_DIR/bootstrap-recovery.log" 2>&1

[[ "$(capture_verifier_fingerprints)" == "$VERIFIERS_BEFORE" ]]

echo "PASS: Original credentials preserved"

[[ "$(admin_query -c "
    SELECT count(*)
    FROM pg_auth_members m
    JOIN pg_roles r ON r.oid = m.member
    WHERE r.rolname IN (
        'situation_migrator',
        'situation_telemetry'
    );
")" == 0 ]]

echo "PASS: No inherited role memberships"

[[ "$(admin_query -c "
    SELECT
        has_database_privilege(
            'situation_telemetry', 'situation', 'CONNECT'
        )
        AND NOT has_database_privilege(
            'situation_telemetry', 'situation', 'CREATE'
        )
        AND NOT has_database_privilege(
            'situation_telemetry', 'situation', 'TEMP'
        )
        AND NOT has_schema_privilege(
            'situation_telemetry', 'topology', 'USAGE'
        );
")" == t ]]

echo "PASS: Restricted database and schema privileges"

[[ "$(admin_query -c "
    SELECT count(*)
    FROM pg_database d
    CROSS JOIN LATERAL aclexplode(
        COALESCE(d.datacl, acldefault('d', d.datdba))
    ) a
    WHERE d.datname = 'situation'
      AND a.grantee = 0;
")" == 0 ]]

echo "PASS: No PUBLIC database privileges"

[[ "$(admin_query -c "
    SELECT count(*)
    FROM pg_namespace n
    CROSS JOIN LATERAL aclexplode(
        COALESCE(n.nspacl, acldefault('n', n.nspowner))
    ) a
    WHERE n.nspname IN (
        'public', 'topology', 'telemetry', 'migration'
    )
    AND a.grantee = 0;
")" == 0 ]]

echo "PASS: No PUBLIC application schema privileges"

echo
echo "=== MV-02: Migration lifecycle ==="

run_flyway migrate
run_flyway migrate
run_flyway validate
run_flyway info

HISTORY_COUNT="$(admin_query -c \
    "SELECT count(*) FROM migration.flyway_schema_history
     WHERE version = '1' AND success;")"

[[ "$HISTORY_COUNT" == 1 ]]

echo "PASS: Single successful V1 migration"

ORIGINAL_MIGRATIONS="$MIGRATIONS"

mkdir "$TMP_DIR/modified-migrations"
chmod 755 "$TMP_DIR/modified-migrations"

cp -R "$MIGRATIONS/." "$TMP_DIR/modified-migrations/"

printf '\n-- Intentional checksum verification change\n' \
    >>"$TMP_DIR/modified-migrations/V1__initial_operational_schema.sql"

chmod a+r \
    "$TMP_DIR/modified-migrations/V1__initial_operational_schema.sql"

MIGRATIONS="$TMP_DIR/modified-migrations"

if run_flyway validate \
    >"$TMP_DIR/checksum-validation.log" 2>&1; then

    echo "FAIL: Modified migration accepted"
    exit 1
fi

grep -Eiq 'checksum mismatch' \
    "$TMP_DIR/checksum-validation.log"

MIGRATIONS="$ORIGINAL_MIGRATIONS"

echo "PASS: Modified migration checksum rejected"

run_flyway validate

echo "PASS: Original migration remains valid"

if run_flyway clean \
    >"$TMP_DIR/clean-disabled.log" 2>&1; then

    echo "FAIL: Flyway clean unexpectedly succeeded"
    exit 1
fi

grep -Eiq 'cleanDisabled|clean.disabled|clean.*disabled' \
    "$TMP_DIR/clean-disabled.log"

echo "PASS: Flyway clean disabled"

for action in clean repair baseline undo; do
    if "$SCRIPT_DIR/migrate.sh" "$action" \
        >"$TMP_DIR/runner-$action.log" 2>&1; then

        echo "FAIL: Migration runner accepted $action"
        exit 1
    fi

    echo "PASS: Migration runner rejects $action"
done

[[ "$(admin_query -c "
    SELECT count(*)
    FROM migration.flyway_schema_history
    WHERE version = '1' AND success;
")" == 1 ]]

echo "PASS: Migration history preserved"

role_query() {
    local role="$1"
    local key="$2"
    shift 2

    python3 - "$TMP_DIR/bootstrap.env" "$key" <<'ROLE_PYTHON' |
from pathlib import Path
import sys

values = dict(
    line.split("=", 1)
    for line in Path(sys.argv[1]).read_text().splitlines()
)

print(values[sys.argv[2]])
ROLE_PYTHON
    docker exec -i "$CONTAINER" sh -ec '
        IFS= read -r PGPASSWORD
        export PGPASSWORD
        export PGCONNECT_TIMEOUT=5

        role="$1"
        shift

        exec psql -X -Atq \
            -h 127.0.0.1 \
            -U "$role" \
            -d situation \
            -v ON_ERROR_STOP=1 \
            -v VERBOSITY=verbose \
            -P pager=off \
            "$@"
    ' -- "$role" "$@"
}

runtime_query() {
    role_query \
        situation_telemetry \
        SITUATION_DB_TELEMETRY_PASSWORD \
        "$@"
}

expect_sql_failure() {
    local label="$1"
    local expected="$2"
    local sql="$3"

    if runtime_query -c "$sql" \
        >"$TMP_DIR/sql-error.log" 2>&1; then
        echo "FAIL: $label unexpectedly succeeded"
        return 1
    fi

    if ! grep -Eq \
        "ERROR:[[:space:]]+$expected:" \
        "$TMP_DIR/sql-error.log"; then
        echo "FAIL: $label returned unexpected SQLSTATE"
        return 1
    fi

    echo "PASS: $label ($expected)"
}

echo
echo "=== MV-03: Schema and data integrity ==="

TABLE_COUNT="$(admin_query -c "
    SELECT count(*)
    FROM pg_tables
    WHERE tableowner = 'situation_migrator'
      AND (
        (schemaname = 'telemetry'
         AND tablename IN (
             'mobile_unit_state', 'processed_events'
         ))
        OR
        (schemaname = 'migration'
         AND tablename = 'flyway_schema_history')
      );
")"

[[ "$TABLE_COUNT" == 3 ]]

echo "PASS: Expected tables and ownership"

INDEX_COUNT="$(admin_query -c "
    SELECT count(*)
    FROM pg_indexes
    WHERE schemaname = 'telemetry'
      AND tablename = 'mobile_unit_state'
      AND indexname = 'mobile_unit_state_position_gist_idx'
      AND indexdef LIKE '%USING gist (position)%';
")"

[[ "$INDEX_COUNT" == 1 ]]

echo "PASS: Spatial GiST index"

runtime_query -c "
    INSERT INTO telemetry.mobile_unit_state (
        mobile_unit_id,
        position,
        altitude_meters,
        last_position_event_id,
        last_position_occurred_seconds,
        last_position_occurred_nanos
    ) VALUES (
        'verification-unit',
        public.ST_SetSRID(
            public.ST_MakePoint(25.7473, 62.2426), 4326
        ),
        125.5,
        '00000000-0000-4000-8000-000000000001',
        1800000000,
        123456789
    );
"

runtime_query -c "
    INSERT INTO telemetry.processed_events (
        event_id,
        event_type,
        schema_version,
        mobile_unit_id,
        occurred_seconds,
        occurred_nanos,
        source
    ) VALUES (
        '00000000-0000-4000-8000-000000000001',
        'telemetry.mobileunit.position',
        1,
        'verification-unit',
        1800000000,
        123456789,
        'migration-verification'
    );
"

echo "PASS: Valid operational data accepted"

expect_sql_failure \
    "Blank mobile unit identifier rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET mobile_unit_id = '   ';"

expect_sql_failure \
    "Invalid longitude rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET position = public.ST_GeomFromText(
         'POINT(181 62)', 4326
     );"

expect_sql_failure \
    "Invalid latitude rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET position = public.ST_GeomFromText(
         'POINT(25 91)', 4326
     );"

expect_sql_failure \
    "Empty geometry rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET position = public.ST_GeomFromText(
         'POINT EMPTY', 4326
     );"

expect_sql_failure \
    "Incorrect SRID rejected" \
    22023 \
    "UPDATE telemetry.mobile_unit_state
     SET position = public.ST_GeomFromText(
         'POINT(25 62)', 3857
     );"

expect_sql_failure \
    "NaN altitude rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET altitude_meters = 'NaN';"

expect_sql_failure \
    "Infinite altitude rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET altitude_meters = 'Infinity';"

expect_sql_failure \
    "Invalid timestamp seconds rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET last_position_occurred_seconds = 253402300800;"

expect_sql_failure \
    "Invalid timestamp nanos rejected" \
    23514 \
    "UPDATE telemetry.mobile_unit_state
     SET last_position_occurred_nanos = 1000000000;"

expect_sql_failure \
    "Null position rejected" \
    23502 \
    "UPDATE telemetry.mobile_unit_state
     SET position = NULL;"

expect_sql_failure \
    "Duplicate mobile unit rejected" \
    23505 \
    "INSERT INTO telemetry.mobile_unit_state
     SELECT * FROM telemetry.mobile_unit_state;"

expect_sql_failure \
    "Duplicate event identifier rejected" \
    23505 \
    "INSERT INTO telemetry.processed_events
     SELECT * FROM telemetry.processed_events;"

expect_sql_failure \
    "Invalid schema version rejected" \
    23514 \
    "INSERT INTO telemetry.processed_events (
        event_id, event_type, schema_version,
        mobile_unit_id, occurred_seconds,
        occurred_nanos, source
     ) VALUES (
        '00000000-0000-4000-8000-000000000002',
        'telemetry.mobileunit.position',
        4294967296,
        'verification-unit',
        1800000000,
        123456789,
        'migration-verification'
     );"

echo
echo "=== MV-04: Runtime access control ==="

runtime_query -c "
    UPDATE telemetry.mobile_unit_state
    SET altitude_meters = 130.5
    WHERE mobile_unit_id = 'verification-unit';
"

[[ "$(runtime_query -c "
    SELECT altitude_meters
    FROM telemetry.mobile_unit_state
    WHERE mobile_unit_id = 'verification-unit';
")" == 130.5 ]]

[[ "$(runtime_query -c "
    SELECT count(*) FROM telemetry.processed_events;
")" == 1 ]]

echo "PASS: Permitted runtime operations"

expect_sql_failure \
    "State deletion denied" \
    42501 \
    "DELETE FROM telemetry.mobile_unit_state;"

expect_sql_failure \
    "Processed event update denied" \
    42501 \
    "UPDATE telemetry.processed_events
     SET source = 'unauthorized';"

expect_sql_failure \
    "Processed event deletion denied" \
    42501 \
    "DELETE FROM telemetry.processed_events;"

expect_sql_failure \
    "Runtime table creation denied" \
    42501 \
    "CREATE TABLE telemetry.unauthorized (id INTEGER);"

expect_sql_failure \
    "Runtime table alteration denied" \
    42501 \
    "ALTER TABLE telemetry.mobile_unit_state
     ADD COLUMN unauthorized INTEGER;"

expect_sql_failure \
    "Runtime table removal denied" \
    42501 \
    "DROP TABLE telemetry.mobile_unit_state;"

expect_sql_failure \
    "Migration history access denied" \
    42501 \
    "SELECT * FROM migration.flyway_schema_history;"

expect_sql_failure \
    "Public schema creation denied" \
    42501 \
    "CREATE TABLE public.unauthorized (id INTEGER);"

expect_sql_failure \
    "Temporary table creation denied" \
    42501 \
    "CREATE TEMP TABLE unauthorized (id INTEGER);"

expect_sql_failure \
    "New schema creation denied" \
    42501 \
    "CREATE SCHEMA unauthorized;"

[[ "$(runtime_query -c "SHOW search_path;")" == \
    "pg_catalog, telemetry, public" ]]

echo "PASS: Runtime search path"

[[ "$(role_query \
    situation_migrator \
    SITUATION_DB_MIGRATOR_PASSWORD \
    -c "SHOW search_path;")" == \
    "pg_catalog, migration, telemetry, public" ]]

echo "PASS: Migration search path"

echo
echo "=== MV-05: Spatial and temporal correctness ==="

SPATIAL_RESULT="$(runtime_query -c "
    SELECT
        public.ST_SRID(position) = 4326
        AND public.ST_X(position) = 25.7473
        AND public.ST_Y(position) = 62.2426
        AND public.ST_Intersects(
            position,
            public.ST_MakeEnvelope(25, 62, 26, 63, 4326)
        )
    FROM telemetry.mobile_unit_state
    WHERE mobile_unit_id = 'verification-unit';
")"

[[ "$SPATIAL_RESULT" == t ]]

echo "PASS: Coordinate order, SRID and spatial query"

TEMPORAL_RESULT="$(runtime_query -c "
    SELECT
        s.last_position_occurred_seconds = 1800000000
        AND s.last_position_occurred_nanos = 123456789
        AND e.occurred_seconds = 1800000000
        AND e.occurred_nanos = 123456789
        AND (
            e.occurred_seconds,
            e.occurred_nanos + 1
        ) > (
            s.last_position_occurred_seconds,
            s.last_position_occurred_nanos
        )
    FROM telemetry.mobile_unit_state s
    JOIN telemetry.processed_events e
      ON e.event_id = s.last_position_event_id
    WHERE s.mobile_unit_id = 'verification-unit';
")"

[[ "$TEMPORAL_RESULT" == t ]]

echo "PASS: Exact nanosecond timestamp preservation"
echo "PASS: Nanosecond-level timestamp comparison"

echo
echo "=== MV-06: Persistence and isolation ==="

DATABASE_ID_BEFORE="$(admin_query -c "
    SELECT system_identifier FROM pg_control_system();
")"

DATA_BEFORE="$(admin_query -c "
    SELECT row_to_json(s)::text
    FROM telemetry.mobile_unit_state s
    ORDER BY mobile_unit_id;
")"

EVENTS_BEFORE="$(admin_query -c "
    SELECT row_to_json(e)::text
    FROM telemetry.processed_events e
    ORDER BY event_id;
")"

HISTORY_BEFORE="$(admin_query -c "
    SELECT row_to_json(h)::text
    FROM migration.flyway_schema_history h
    ORDER BY installed_rank;
")"

CONTAINER_ID_BEFORE="$(docker inspect \
    --format '{{.Id}}' "$CONTAINER")"

docker logs "$CONTAINER" \
    >"$TMP_DIR/postgresql-before.log" 2>&1

docker stop --time 30 "$CONTAINER" >/dev/null
docker rm "$CONTAINER" >/dev/null

CONTAINER_CREATED=0

create_database_container
wait_for_database

CONTAINER_ID_AFTER="$(docker inspect \
    --format '{{.Id}}' "$CONTAINER")"

[[ "$CONTAINER_ID_BEFORE" != "$CONTAINER_ID_AFTER" ]]

[[ "$(admin_query -c "
    SELECT system_identifier FROM pg_control_system();
")" == "$DATABASE_ID_BEFORE" ]]

echo "PASS: Database container recreated with original volume"

run_bootstrap >"$TMP_DIR/bootstrap-recreated.log" 2>&1
run_flyway migrate
run_flyway validate

[[ "$(admin_query -c "
    SELECT row_to_json(s)::text
    FROM telemetry.mobile_unit_state s
    ORDER BY mobile_unit_id;
")" == "$DATA_BEFORE" ]]

[[ "$(admin_query -c "
    SELECT row_to_json(e)::text
    FROM telemetry.processed_events e
    ORDER BY event_id;
")" == "$EVENTS_BEFORE" ]]

[[ "$(admin_query -c "
    SELECT row_to_json(h)::text
    FROM migration.flyway_schema_history h
    ORDER BY installed_rank;
")" == "$HISTORY_BEFORE" ]]

[[ "$(capture_verifier_fingerprints)" == "$VERIFIERS_BEFORE" ]]

echo "PASS: Operational state preserved"
echo "PASS: Processed event records preserved"
echo "PASS: Migration history preserved"
echo "PASS: Database credentials preserved"

[[ "$(runtime_query -c "
    SELECT count(*) FROM telemetry.mobile_unit_state;
")" == 1 ]]

echo "PASS: Runtime access after container recreation"

docker logs "$CONTAINER" \
    >"$TMP_DIR/postgresql-after.log" 2>&1

echo
echo "=== Credential leakage verification ==="

python3 - "$TMP_DIR" <<'LOG_PYTHON'
from pathlib import Path
import re
import sys

directory = Path(sys.argv[1])

credentials = set()

for path in directory.glob("*.env"):
    credentials.update(
        re.findall(
            r"PASSWORD=([0-9a-f]{64})$",
            path.read_text(),
            re.MULTILINE,
        )
    )

assert len(credentials) == 6

logs = list(directory.glob("*.log"))

assert logs

for path in logs:
    content = path.read_text(errors="replace")

    for credential in credentials:
        if credential in content:
            sys.exit(
                f"FAIL: Plaintext credential in {path.name}"
            )

    if "SCRAM-SHA-256$" in content:
        sys.exit(
            f"FAIL: SCRAM verifier in {path.name}"
        )

print("PASS: No plaintext credentials in captured logs")
print("PASS: No SCRAM verifiers in captured logs")
print(f"Log files inspected: {len(logs)}")
LOG_PYTHON

echo
echo "=== Verify development container identities ==="

DEV_AFTER="$(development_snapshot | sort)"

[[ "$DEV_BEFORE" == "$DEV_AFTER" ]]

echo "PASS: Development container identities unchanged"

echo
echo "PASS: Complete migration verification"

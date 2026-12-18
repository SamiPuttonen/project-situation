#!/usr/bin/env bash

# Project SITUATION
# Bootstrap database roles and schemas.
# Does not execute application schema migrations.

set -euo pipefail
set +x

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
INFRA_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"

SQL_FILE="$INFRA_DIR/postgresql/bootstrap/roles-and-schemas.sql"

ENV_FILE="${SITUATION_DB_ENV_FILE:-$INFRA_DIR/.env}"
CONTAINER="${SITUATION_DB_CONTAINER:-situation-postgresql}"

command -v docker >/dev/null
command -v python3 >/dev/null

if [[ ! -s "$SQL_FILE" ]]; then
    echo "ERROR: Bootstrap SQL file missing." >&2
    exit 1
fi

echo "=== Database bootstrap preflight ==="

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

if ! docker exec "$CONTAINER" \
    pg_isready \
    -h 127.0.0.1 \
    -U situation_admin \
    -d situation \
    >/dev/null 2>&1; then
    echo "ERROR: PostgreSQL is not ready." >&2
    exit 1
fi

echo "PASS: PostgreSQL ready"

echo
echo "=== Bootstrap database roles and schemas ==="

python3 - "$ENV_FILE" "$SQL_FILE" <<'PYTHON' |
from pathlib import Path
import base64
import hashlib
import hmac
import re
import secrets
import sys

content = Path(sys.argv[1]).read_text()
sql = Path(sys.argv[2]).read_text()

def scram_verifier(password):
    """Generate a PostgreSQL-compatible SCRAM-SHA-256 verifier."""
    iterations = 4096
    salt = secrets.token_bytes(16)

    salted_password = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode("ascii"),
        salt,
        iterations,
    )

    client_key = hmac.digest(
        salted_password, b"Client Key", "sha256"
    )

    stored_key = hashlib.sha256(client_key).digest()

    server_key = hmac.digest(
        salted_password, b"Server Key", "sha256"
    )

    def encode(value):
        return base64.b64encode(value).decode("ascii")

    return (
        f"SCRAM-SHA-256${iterations}:{encode(salt)}"
        f"${encode(stored_key)}:{encode(server_key)}"
    )

def credential(key):
    matches = re.findall(
        rf"^{key}=([0-9a-f]{{64}})$",
        content,
        re.MULTILINE,
    )

    if len(matches) != 1:
        sys.exit("ERROR: Invalid credential configuration.")

    return matches[0]

admin = credential("SITUATION_DB_PASSWORD")
migrator = credential("SITUATION_DB_MIGRATOR_PASSWORD")
telemetry = credential("SITUATION_DB_TELEMETRY_PASSWORD")

print(admin)
print(r"\set migrator_password " + scram_verifier(migrator))
print(r"\set telemetry_password " + scram_verifier(telemetry))
print(sql, end="")
PYTHON
docker exec -i "$CONTAINER" sh -ec '
    IFS= read -r PGPASSWORD
    export PGPASSWORD

    exec psql \
        -X \
        -q \
        -h 127.0.0.1 \
        -U situation_admin \
        -d situation \
        -v ON_ERROR_STOP=1 \
        -v VERBOSITY=terse \
        -v SHOW_CONTEXT=never \
        -P pager=off
'

echo
echo "=== Verify application role authentication ==="

verify_role_authentication() {
    local role="$1"
    local key="$2"
    local actual

    if ! actual="$(
        python3 - "$ENV_FILE" "$key" <<'AUTH_PYTHON' |
from pathlib import Path
import re
import sys

content = Path(sys.argv[1]).read_text()
key = sys.argv[2]

matches = re.findall(
    rf"^{key}=([0-9a-f]{{64}})$",
    content,
    re.MULTILINE,
)

if len(matches) != 1:
    sys.exit("ERROR: Invalid credential configuration.")

print(matches[0])
AUTH_PYTHON
        docker exec -i "$CONTAINER" sh -ec '
            IFS= read -r PGPASSWORD
            export PGPASSWORD
            export PGCONNECT_TIMEOUT=5

            exec psql \
                -X \
                -Atq \
                -h 127.0.0.1 \
                -U "$1" \
                -d situation \
                -v ON_ERROR_STOP=1 \
                -c "SELECT current_user;"
        ' -- "$role"
    )"; then
        echo "ERROR: Authentication failed for $role." >&2
        echo "Existing passwords are not changed by bootstrap." >&2
        return 1
    fi

    if [[ "$actual" != "$role" ]]; then
        echo "ERROR: Unexpected authenticated identity." >&2
        return 1
    fi

    echo "PASS: Authentication verified for $role"
}

verify_role_authentication \
    situation_migrator \
    SITUATION_DB_MIGRATOR_PASSWORD

verify_role_authentication \
    situation_telemetry \
    SITUATION_DB_TELEMETRY_PASSWORD

echo
echo "PASS: Database role and schema bootstrap"

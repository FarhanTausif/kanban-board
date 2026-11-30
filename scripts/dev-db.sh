#!/usr/bin/env bash
#
# Idempotently create the application role and databases.
#
# Requires a PostgreSQL superuser connection. On Ubuntu the simplest form is:
#   PGSUPERUSER=postgres PGPASSWORD='<postgres-password>' ./scripts/dev-db.sh
# or run the printed SQL manually as the postgres OS user.
#
set -euo pipefail

APP_DB="${KANBAN_DB_NAME:-kanban_db}"
TEST_DB="${KANBAN_TEST_DB_NAME:-kanban_test}"
APP_USER="${KANBAN_DB_USERNAME:-kanban_user}"
APP_PASSWORD="${KANBAN_DB_PASSWORD:-}"
PG_HOST="${PGHOST:-localhost}"
PG_PORT="${PGPORT:-5432}"

if [[ -z "$APP_PASSWORD" ]]; then
    cat >&2 <<'EOF'
KANBAN_DB_PASSWORD is required.

  export KANBAN_DB_PASSWORD='choose-a-local-password'
  ./scripts/dev-db.sh
EOF
    exit 1
fi

admin_psql() {
    if [[ -n "${PGSUPERUSER:-}" ]]; then
        PGPASSWORD="${PGSUPERPASSWORD:-${PGPASSWORD:-}}" psql -w -h "$PG_HOST" -p "$PG_PORT" \
            -U "$PGSUPERUSER" -d postgres -v ON_ERROR_STOP=1 "$@"
    elif psql -w -h "$PG_HOST" -p "$PG_PORT" -U postgres -d postgres \
            -tAc 'SELECT 1' >/dev/null 2>&1; then
        psql -w -h "$PG_HOST" -p "$PG_PORT" -U postgres -d postgres \
            -v ON_ERROR_STOP=1 "$@"
    elif command -v sudo >/dev/null 2>&1 && sudo -n -u postgres true 2>/dev/null; then
        sudo -u postgres psql -v ON_ERROR_STOP=1 "$@"
    else
        cat >&2 <<EOF
Cannot connect as a PostgreSQL superuser on ${PG_HOST}:${PG_PORT}.

Set PGSUPERUSER (and PGSUPERPASSWORD if needed):

  PGSUPERUSER=postgres PGPASSWORD='<postgres-password>' ./scripts/dev-db.sh

or run as the postgres OS user:

  sudo -u postgres psql -c "CREATE ROLE ${APP_USER} LOGIN PASSWORD '<password>';"
  sudo -u postgres createdb -O ${APP_USER} ${APP_DB}
  sudo -u postgres createdb -O ${APP_USER} ${TEST_DB}
EOF
        exit 2
    fi
}

echo "Creating/updating role '${APP_USER}'..."
admin_psql -v app_user="$APP_USER" -v app_password="$APP_PASSWORD" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'app_user', :'app_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'app_user')
\gexec

SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L', :'app_user', :'app_password')
\gexec
SQL

for db in "$APP_DB" "$TEST_DB"; do
    echo "Creating database '${db}' if missing..."
    admin_psql -v db="$db" -v owner="$APP_USER" <<'SQL'
SELECT format('CREATE DATABASE %I OWNER %I', :'db', :'owner')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'db')
\gexec
SQL
done

echo "Verifying application connection..."
PGPASSWORD="$APP_PASSWORD" psql -w -h "$PG_HOST" -p "$PG_PORT" -U "$APP_USER" -d "$APP_DB" \
    -tAc 'SELECT current_database(), current_user' >/dev/null
PGPASSWORD="$APP_PASSWORD" psql -w -h "$PG_HOST" -p "$PG_PORT" -U "$APP_USER" -d "$TEST_DB" \
    -tAc 'SELECT current_database(), current_user' >/dev/null

cat <<EOF

Done. Export these before running the app or tests:

  export KANBAN_DB_USERNAME='${APP_USER}'
  export KANBAN_DB_PASSWORD='<the password you set>'

Databases: ${APP_DB} (app), ${TEST_DB} (tests)
EOF

#!/usr/bin/env bash
#
# Creates the user that Debezium reads the outbox with. Development only: it runs from
# /docker-entrypoint-initdb.d of the postgres image, once, when the database is created; apply a change with
# `docker compose down -v`. Production creates the user on its own, with SELECT on outbox_events only.
#
# The user can:
#   - log in and use logical replication (REPLICATION), to create its slot and read the WAL through the
#     publication of the outbox, created by its migration;
#   - read the tables that the owner of the database creates (Flyway), so it can read outbox_events, which
#     does not exist yet when this script runs. Only the outbox reaches it through the WAL, because the
#     publication contains no other table.
#
# Environment:
#   POSTGRES_USER, POSTGRES_DB  set by the postgres image: the owner of the database and its name
#   DEBEZIUM_DB_USER            the user to create
#   DEBEZIUM_DB_PASSWORD        its password

set -euo pipefail

: "${DEBEZIUM_DB_USER:?DEBEZIUM_DB_USER is not set}"
: "${DEBEZIUM_DB_PASSWORD:?DEBEZIUM_DB_PASSWORD is not set}"

# Values are passed as psql variables, which quote them (:"identifier", :'literal').
psql --variable ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
    --set owner="$POSTGRES_USER" \
    --set debezium_user="$DEBEZIUM_DB_USER" \
    --set debezium_password="$DEBEZIUM_DB_PASSWORD" <<'SQL'
CREATE ROLE :"debezium_user" WITH LOGIN REPLICATION PASSWORD :'debezium_password';

ALTER DEFAULT PRIVILEGES FOR ROLE :"owner" IN SCHEMA public
    GRANT SELECT ON TABLES TO :"debezium_user";
SQL

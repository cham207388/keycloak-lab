#!/bin/bash
set -euo pipefail

# Creates the bank database and user. Runs only on first Postgres volume init.
# Env vars are injected by docker-compose from .env (BANK_DB_*).

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    CREATE USER ${BANK_DB_USER} WITH PASSWORD '${BANK_DB_PASSWORD}';
    CREATE DATABASE ${BANK_DB_NAME} OWNER ${BANK_DB_USER};
    GRANT ALL PRIVILEGES ON DATABASE ${BANK_DB_NAME} TO ${BANK_DB_USER};
EOSQL

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "${BANK_DB_NAME}" <<-EOSQL
    GRANT ALL ON SCHEMA public TO ${BANK_DB_USER};
EOSQL

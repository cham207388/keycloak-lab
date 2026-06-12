# Keycloak Bank POC — Stage 1.5 (Spring Boot 4 Resource Server + Banking API)

Spring Boot 4 / Java 25 REST API protected by Keycloak 26 as an OAuth2 Resource Server, with a
Postgres-backed banking domain (accounts, deposits, withdrawals, Zelle-style transfers).
See `keycloak-spring-java.md` for the full learning plan and exercises.

## Stack

| Component | Where | Port |
| --- | --- | --- |
| Keycloak 26.6 | Docker Compose | 8080 (HTTP), 9000 (health/metrics) |
| PostgreSQL 17 | Docker Compose | **5433** on host (`keycloak` + `bank` databases) |
| Spring Boot 4 API (`poc-api`) | local Gradle | 8081 |

The realm `poc-realm` is seeded from `keycloak/realm-export/poc-realm-realm.json` on startup
(`--import-realm`). Self-registration is enabled — new users get the `app-user` role automatically.

| User | Password | Realm roles |
| --- | --- | --- |
| alice | alice | app-user |
| bob | bob | app-user, app-admin |

Keycloak admin console: http://localhost:8080 (`admin` / `admin` from `.env`).

## Run

```bash
cp .env.example .env       # once
make reset && make up      # first run OR after changing db/init or realm export
make run                   # Spring API on :8081 (separate terminal)
```

**Prerequisite:** `make run` requires Docker Compose up — the API connects to Postgres on
`localhost:5433` (database `bank`). If the bank database is missing, run `make reset && make up`
so `db/init/01-bank-db.sh` creates it (init scripts only run on a fresh volume).

## Bank API

All bank endpoints require a Bearer token except `/api/public/**` and `/actuator/health`.
Ownership is enforced by matching the JWT `sub` claim to `accounts.owner_subject`. Attempts to
access another user's account return **404** (not 403) to avoid account-number enumeration.

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/accounts` | Open account (`CHECKING` or `SAVINGS`) |
| `GET` | `/api/accounts` | List my accounts |
| `GET` | `/api/accounts/{accountNumber}` | Get my account |
| `POST` | `/api/accounts/{accountNumber}/deposit` | Deposit funds |
| `POST` | `/api/accounts/{accountNumber}/withdraw` | Withdraw funds (422 if insufficient) |
| `POST` | `/api/transfers` | Transfer to username or 10-digit account number |
| `GET` | `/api/accounts/{accountNumber}/transactions` | Paged transaction history |
| `DELETE` | `/api/accounts/{accountNumber}` | Close account (balance must be zero) |
| `GET` | `/api/admin/accounts` | Admin: list all accounts (paged) |

**Login / logout:** obtain a JWT from Keycloak (password grant in Postman/curl for now; PKCE in
the future React UI). Logout = discard the token / Keycloak end-session — the API is stateless.

**Self-registration:** open http://localhost:8080 → select `poc-realm` → Register. After signup,
request a token with the password grant — the default `app-user` role is already present.

Example flow:

```bash
TOKEN=$(make -s token-alice)
curl -s -X POST http://localhost:8081/api/accounts \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"type":"CHECKING"}' | jq
```

## Test

Automated (Testcontainers Postgres + synthetic JWTs — Docker required):

```bash
make test
```

Manual security matrix:

```bash
make verify
```

## Test with Postman

Import `postman/keycloak-poc.postman_collection.json`. Run folders **in order** with the
Collection Runner (`make up` + `make run` must be running).

| Folder | What it proves |
| --- | --- |
| `1. Public (no token)` | Public endpoints open; protected → 401 |
| `2. As alice` | Token + `/api/user/me`; admin dashboard → 403 |
| `3. As bob` | Admin dashboard → 200 |
| `4. Token utilities` | Client credentials + refresh token |
| `5. Bank - as alice` | Open account, deposit, withdraw, list, history |
| `6. Bank - setup bob + transfers` | Bob account + Zelle-style transfers by username and account number |
| `7. Bank - isolation` | Alice cannot view or deposit to Bob's account (404) |
| `8. Admin oversight` | Bob lists all accounts; Alice → 403 |

Collection variables `{{alice_account_number}}` and `{{bob_account_number}}` are set automatically
by the open-account requests. Re-run folder 5 before folder 6 if you reset the database.

## How it works

- **Identity:** Keycloak issues JWTs; Spring validates offline via `issuer-uri`.
- **Authorization:** `KeycloakRoleConverter` maps `realm_access.roles` → `ROLE_*`; filter chain +
  `@PreAuthorize` guard admin routes.
- **Bank data:** Flyway schema in `app/src/main/resources/db/migration/`; append-only transaction
  ledger; pessimistic locking with deterministic lock ordering on transfers.
- **Isolation:** service layer compares `owner_subject` to JWT `sub`; wrong owner → 404.

## Next

Stage 2 — React 19 banking SPA (`keycloak-js`, PKCE) consuming this API. The `poc-web` public
client is already defined in the realm export.

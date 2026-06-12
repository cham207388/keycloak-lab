# Keycloak Bank POC — Full Stack

Spring Boot 4 / Java 25 REST API + React 19 SPA, protected by Keycloak 26 with Authorization Code + PKCE.
See `keycloak-spring-java.md` for learning checkpoints and exercises.

## Stack

| Component | Where | Port |
| --- | --- | --- |
| Keycloak 26.6 | Docker Compose | 8080 (HTTP), 9000 (health/metrics) |
| PostgreSQL 17 | Docker Compose | **5433** on host (`keycloak` + `bank` databases) |
| Spring Boot API (`poc-api`) | local Gradle | 8081 |
| React SPA (`poc-web`) | Vite dev server | 5173 |

The realm `poc-realm` is seeded from `keycloak/realm-export/poc-realm-realm.json`. Self-registration is enabled.

| User | Password | Roles |
| --- | --- | --- |
| ebrahim | Password@123 | app-user |
| baicham | Password@123 | app-user, app-admin |

Keycloak admin console: http://localhost:8080 (`admin` / `admin` from `.env`).

## Run (three terminals)

```bash
cp .env.example .env          # once (root)
make reset && make up         # first run OR after realm/db init changes
make run                      # terminal 1 — API on :8081
make web-install && make web-dev   # terminal 2 — SPA on :5173
```

Open http://localhost:5173 — login via Keycloak (PKCE). Tokens stay in `keycloak-js` memory only.

## Bank API

Ownership enforced via JWT `sub` → `accounts.owner_subject`. Non-owned accounts return **404**.

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/accounts` | Open account |
| `GET` | `/api/accounts` | List my accounts |
| `GET` | `/api/accounts/{accountNumber}` | Get my account |
| `POST` | `/api/accounts/{accountNumber}/deposit` | Deposit |
| `POST` | `/api/accounts/{accountNumber}/withdraw` | Withdraw |
| `POST` | `/api/transfers` | Transfer (username or account number) |
| `GET` | `/api/accounts/{accountNumber}/transactions` | Transaction history |
| `DELETE` | `/api/accounts/{accountNumber}` | Close account (balance = 0) |
| `GET` | `/api/admin/accounts` | Admin: all accounts |

## SPA routes (`createBrowserRouter`)

| Route | Page | Auth |
| --- | --- | --- |
| `/` | Landing | Public |
| `/dashboard` | Accounts overview | Login required |
| `/accounts/new` | Open account | Login required |
| `/accounts/:accountNumber` | Deposit / withdraw / history | Login required |
| `/transfer` | Zelle-style transfer | Login required |
| `/profile` | Token claims inspector | Login required |
| `/admin` | All accounts table | `app-admin` |
| `/forbidden` | Access denied | Public |

## Test

```bash
make test       # backend (Testcontainers + synthetic JWTs)
make web-test   # frontend (Vitest)
make verify     # curl security matrix
```

Import `postman/keycloak-poc.postman_collection.json` for the full API matrix including bank operations.

## Browser verification

1. Anonymous: landing page loads; `/dashboard` redirects to Keycloak login.
2. **ebrahim**: open account → deposit → transfer $25 to `baicham` by username.
3. **ebrahim** visits `/admin` → forbidden UI (API returns 403).
4. **baicham**: `/admin` lists all accounts.
5. Register a new user via Keycloak → login in SPA → open account → receive transfer from ebrahim.

## How it works

- **Auth:** Keycloak issues JWTs; SPA uses `keycloak-js` with PKCE. Redux stores `{ authenticated, username, roles }` only — never tokens.
- **API:** Spring validates JWTs offline via `issuer-uri`; `KeycloakRoleConverter` maps `realm_access.roles`.
- **CORS:** `http://localhost:5173` allowed in `SecurityConfig`.
- **Bank data:** Flyway schema; pessimistic locking on transfers.

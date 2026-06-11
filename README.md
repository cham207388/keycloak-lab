# Keycloak Full-Stack POC — Stage 1 (Spring Boot 4 Resource Server)

Spring Boot 4 / Java 25 REST API protected by Keycloak 26 as an OAuth2 Resource Server.
See `keycloak-spring-java.md` for the full implementation plan, learning checkpoints, and exercises.

## Stack

| Component | Where | Port |
| --- | --- | --- |
| Keycloak 26.6 | Docker Compose | 8080 (HTTP), 9000 (health/metrics) |
| PostgreSQL 17 (Keycloak's DB) | Docker Compose | internal only |
| Spring Boot 4 API (`poc-api`) | local Gradle | 8081 |

The realm `poc-realm` is seeded from `keycloak/realm-export/poc-realm-realm.json` on startup
(`--import-realm`). Note the filename: Keycloak's directory importer requires `<realm>-realm.json`.

| User | Password | Realm roles |
| --- | --- | --- |
| alice | alice | app-user |
| bob | bob | app-user, app-admin |

Keycloak admin console: http://localhost:8080 (`admin` / `admin` from `.env`).

## Run

```bash
cp .env.example .env       # once
make up                    # Keycloak + Postgres
make run                   # Spring API on :8081 (separate terminal)
```

Reset everything (DB volume destroyed, realm re-imports):

```bash
make reset && make up
```

## Test

Automated (no Keycloak needed — synthetic JWTs via spring-security-test):

```bash
make test
```

Manual authorization matrix against the live stack:

```bash
make verify
```

Expected:

| Request | Token | Result |
| --- | --- | --- |
| `GET /api/public/info` | none | 200 |
| `GET /api/user/me` | none | 401 |
| `GET /api/user/me` | alice | 200 |
| `GET /api/admin/dashboard` | alice | 403 |
| `GET /api/admin/dashboard` | bob | 200 |

Grab a token and poke around (`/api/user/me` echoes all claims — use it as your token inspector):

```bash
TOKEN=$(make -s token-alice)
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/user/me | jq
echo $TOKEN | cut -d. -f2 | base64 -d | jq   # decode the payload locally
```

## How it works

- `app/src/main/resources/application.yaml` — the single `issuer-uri` property makes Spring
  fetch the OIDC discovery document and JWKS, then validate signature/issuer/expiry offline
  on every request. Keycloak is never called per-request.
- `config/KeycloakRoleConverter` — maps Keycloak's nested `realm_access.roles` claim to
  `ROLE_*` authorities.
- `config/SecurityConfig` — stateless filter chain: `/api/public/**` open,
  `/api/admin/**` requires `app-admin`, everything else authenticated; principal name is
  `preferred_username`.
- The `poc-api`/`poc-web` clients carry an audience mapper adding `aud: poc-api` to access
  tokens — the prerequisite for audience validation (plan §Phase 6).

## Next

Stage 2 (React 19 SPA with `keycloak-js`, PKCE) — see plan §6. The `poc-web` public client
is already defined in the realm export.

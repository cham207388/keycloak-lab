# Keycloak Full-Stack POC — Spring Boot 4 Resource Server + React 19 SPA

A self-contained implementation plan for an enterprise-style POC protected by Keycloak, built in two stages:

- Stage 1 — Backend: Spring Boot 4 REST API validating JWTs as an OAuth2 Resource Server.
- Stage 2 — Frontend: React 19 + TypeScript SPA logging in via Keycloak (Authorization Code + PKCE with `keycloak-js`), routing with `createBrowserRouter`, Redux Toolkit for UI state.

Everything runs locally with Docker Compose (Keycloak + Postgres) plus local dev servers.

This document is both:

1. An implementation spec — hand it to an AI agent (or follow it yourself) in an empty project folder and build the POC end to end.
2. A learning template — each phase ends with a "Learning checkpoint" and the final section contains hands-on Keycloak exercises that build on the working POC.

---

## 1. Goals

- Understand core Keycloak concepts: realms, clients, roles, users, tokens, mappers.
- Stand up Keycloak 26.x + PostgreSQL with Docker Compose, seeded by a realm import (repeatable, no manual clicking).
- Build a Spring Boot 4 / Java 25 / Gradle 9 REST API that:
  - Validates Keycloak-issued JWT access tokens (no deprecated Keycloak adapters — pure Spring Security 7).
  - Maps Keycloak realm roles to Spring Security authorities.
  - Enforces endpoint- and method-level authorization (`@PreAuthorize`).
- Use modern Java idioms: records for all DTOs, Lombok for service/controller boilerplate.
- Test the full flow with curl and automated tests (`spring-security-test`), no running Keycloak needed for unit tests.
- Stage 2: experience Keycloak from the browser side — login redirect, PKCE, silent SSO, token refresh, logout — with a React 19 SPA that consumes the Stage 1 API and renders UI based on roles.

## 2. Architecture

```mermaid
flowchart LR
    subgraph compose [Docker Compose]
        KC[Keycloak 26.x]
        PG[(PostgreSQL 17)]
        KC --> PG
    end
    Client[curl / Postman] -->|"1. POST /token (user credentials)"| KC
    KC -->|"2. JWT access token"| Client
    Client -->|"3. GET /api/... + Bearer JWT"| API[Spring Boot 4 Resource Server]
    API -->|"4. Fetch JWKS once (issuer-uri)"| KC
    API -->|"5. Validate signature, issuer, expiry, roles"| API
```

Key point: the resource server never talks to Keycloak per request. It fetches the realm's public keys (JWKS) at startup and validates tokens offline. If Keycloak is down, already-issued tokens still validate until they expire.

## 3. Tech Stack (verified June 2026)

### Backend (Stage 1)

- Java 25 (LTS), via Gradle toolchain (`languageVersion = JavaLanguageVersion.of(25)`)
- Spring Boot 4.0.x (latest patch) — Spring Framework 7, Spring Security 7
- Gradle 9.x with Kotlin DSL (Spring Boot 4 supports Gradle 8.14+ and 9.x)
- Lombok 1.18.40+ (first version with JDK 25 support; Spring Boot 4 BOM manages a compatible version — do not pin an older one)
- Keycloak 26.x (`quay.io/keycloak/keycloak:26.x`)
- PostgreSQL 17 (Keycloak's database — the Spring app itself has no database)

Dependencies:

```kotlin
dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    compileOnly("org.projectlombok:lombok")
    annotationProcessor("org.projectlombok:lombok")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
}
```

Note on JDK 23+: javac disables annotation processing by default (`-proc:none`). Gradle's `annotationProcessor` configuration passes the processor path explicitly, so Lombok works without extra flags. If compilation ever fails with "cannot find symbol" on Lombok-generated members, this is the first thing to check.

### Frontend (Stage 2)

- React 19 + TypeScript, built with Vite (dev server on port 5173)
- `react-router` v7 in data mode — `createBrowserRouter` + `RouterProvider`
- Redux Toolkit (`@reduxjs/toolkit` + `react-redux`) for UI/auth state only; API calls go through a small typed `fetch` wrapper (no RTK Query in this POC)
- `keycloak-js` (official adapter, version matching the Keycloak server major) for Authorization Code + PKCE login
- Testing: Vitest + React Testing Library

Frontend principles:

- The SPA is a public client — it can never hold a secret. PKCE replaces the secret.
- Tokens live inside the `keycloak-js` instance (in memory), never in `localStorage` and never in the Redux store. Redux stores derived, non-sensitive state: authenticated flag, username, roles.
- The access token is read at request time (`keycloak.token`) after `keycloak.updateToken(30)`, so it is always fresh.

### Spring Security 7 gotchas (vs. older tutorials)

- Lambda DSL only — `.and()` chaining is removed.
- `AntPathRequestMatcher` / `MvcRequestMatcher` removed — use `requestMatchers("/api/**")` (PathPattern-based).
- The old `keycloak-spring-boot-starter` adapter is long dead. Do not use it, and distrust any tutorial that does.

### Lombok vs. records — when to use which

| Construct | Use | Why |
| --- | --- | --- |
| API request/response DTOs | Java `record` | Immutable, value semantics, no Lombok needed, Jackson 3 supports records natively |
| Internal value objects | Java `record` | Same as above |
| Controllers / services / config | Lombok `@RequiredArgsConstructor` + `@Slf4j` | Constructor injection and logger without boilerplate; these are stateful Spring beans, not values |
| Never | `@Data` on JPA entities or DTOs | `@Data` on entities breaks equals/hashCode with lazy loading; records replace it for DTOs |

Rule of thumb for this project: records for data, Lombok for beans.

## 4. Project Layout

All paths relative to the project root (the new folder you create):

```
.
├── docker-compose.yml
├── .env.example                  # template, committed
├── .env                          # real credentials, gitignored
├── .gitignore
├── Makefile                      # up / down / token / test shortcuts
├── README.md                     # how to run + test + learn
├── db/
│   └── init/
│       └── 01-bank-db.sh         # creates bank DB/user on first Postgres volume init
├── postman/
│   └── keycloak-poc.postman_collection.json
├── keycloak/
│   └── realm-export/
│       └── poc-realm-realm.json  # realm seed, auto-imported on startup (importer requires <realm>-realm.json naming)
└── app/
    ├── build.gradle
    ├── settings.gradle
    ├── gradle/wrapper/           # Gradle 9 wrapper
    └── src/
        ├── main/java/com/abc/keycloak/app/
        │   ├── AppApplication.java
        │   ├── config/
        │   │   ├── SecurityConfig.java
        │   │   └── KeycloakRoleConverter.java
        │   ├── domain/
        │   │   ├── Account.java
        │   │   ├── TransactionEntry.java
        │   │   └── enums (AccountType, AccountStatus, TransactionType)
        │   ├── repository/
        │   │   ├── AccountRepository.java
        │   │   └── TransactionRepository.java
        │   ├── api/
        │   │   ├── AccountController.java
        │   │   ├── TransferController.java
        │   │   ├── PublicController.java
        │   │   ├── UserController.java
        │   │   ├── AdminController.java
        │   │   ├── GlobalExceptionHandler.java
        │   │   └── dto/ (records)
        │   └── service/
        │       ├── AccountService.java
        │       ├── TransferService.java
        │       └── UserProfileService.java
        ├── main/resources/
        │   ├── application.yaml
        │   └── db/migration/V1__bank_schema.sql
        └── test/java/com/abc/keycloak/app/
            ├── TestcontainersConfiguration.java
            ├── SecurityIntegrationTest.java
            └── BankIntegrationTest.java
```

The service layer is deliberately thin — it exists to demonstrate the Lombok bean pattern and method-level security on services, which is where enterprise codebases enforce it.

Stage 2 adds a `web/` folder next to `app/`:

```
└── web/
    ├── index.html
    ├── package.json
    ├── vite.config.ts
    ├── tsconfig.json
    ├── public/
    │   └── silent-check-sso.html     # used by keycloak-js silent SSO
    └── src/
        ├── main.tsx                  # init keycloak BEFORE rendering, then RouterProvider + Redux Provider
        ├── router.tsx                # createBrowserRouter route tree
        ├── auth/
        │   ├── keycloak.ts           # singleton Keycloak instance + init guard
        │   └── RequireAuth.tsx       # route wrapper: auth + optional role check
        ├── store/
        │   ├── store.ts
        │   └── authSlice.ts          # { authenticated, username, roles } — no tokens
        ├── api/
        │   └── client.ts             # typed fetch wrapper: updateToken(30) -> Bearer header
        ├── pages/
        │   ├── HomePage.tsx          # public, calls /api/public/info
        │   ├── ProfilePage.tsx       # protected, calls /api/user/me
        │   ├── AdminPage.tsx         # requires app-admin, calls /api/admin/dashboard
        │   └── ForbiddenPage.tsx     # 403 landing
        └── components/
            ├── Layout.tsx            # nav + <Outlet/>, login/logout buttons
            └── RoleGate.tsx          # conditional rendering by role
```

## 5. Stage 1 — Backend Implementation Phases

### Phase 1 — Keycloak infrastructure (Docker Compose)

`docker-compose.yml` with two services:

- `postgres` (postgres:17-alpine): named volume for data, healthcheck (`pg_isready -U keycloak -d keycloak`).
- `keycloak` (quay.io/keycloak/keycloak:26.x):
  - `command: start-dev --import-realm` (dev mode is fine for a local POC; production differences are in Phase 6)
  - `KC_DB: postgres`, `KC_DB_URL: jdbc:postgresql://postgres:5432/keycloak`, DB credentials from `.env`
  - `KC_BOOTSTRAP_ADMIN_USERNAME` / `KC_BOOTSTRAP_ADMIN_PASSWORD` from `.env`
  - `KC_HEALTH_ENABLED: true` (health endpoints are on the management port 9000, not 8080)
  - Port `8080` exposed (the Spring app will run on `8081` to avoid the conflict)
  - Mounts `./keycloak/realm-export` to `/opt/keycloak/data/import`
  - `depends_on: postgres: condition: service_healthy`

`.env.example` documents every variable; `.gitignore` excludes `.env`.

Verify: `docker compose up -d`, then admin console at `http://localhost:8080` and
`curl http://localhost:8080/realms/poc-realm/.well-known/openid-configuration` returns the realm's OIDC discovery document.

> Learning checkpoint — you should be able to answer:
> - Why does Keycloak need its own database, and what is stored there?
> - What is the difference between `start-dev` and `start`?
> - What does the OIDC discovery document contain, and who consumes it?

### Phase 2 — Realm configuration as code

Create realm `poc-realm` (never put applications in the `master` realm), exported to `keycloak/realm-export/poc-realm-realm.json`:

- Realm roles: `app-user`, `app-admin`
- Client `poc-api`:
  - Confidential (client authentication on), with a known secret for the POC
  - `Direct access grants` enabled — allows the password grant for easy curl testing (POC only; disabled in real systems)
  - `Service accounts roles` enabled — allows the client-credentials grant (machine-to-machine exercise later)
  - Audience mapper: a "Audience" protocol mapper on the client's dedicated scope adding `poc-api` to the `aud` claim. Without this, Keycloak tokens often carry only `aud: account`, and audience validation (Phase 6) would fail.
- Client `poc-web` (used in Stage 2, but define it in the realm export now so the import stays the single source of truth):
  - Public client (client authentication OFF — a browser cannot keep a secret), `Standard flow` enabled only (no direct access grants)
  - Valid redirect URIs: `http://localhost:5173/*`; Valid post logout redirect URIs: `http://localhost:5173/*`; Web origins: `http://localhost:5173` (Keycloak's own CORS for the token endpoint)
  - Audience mapper adding `poc-api` to `aud` — tokens minted for the SPA must be accepted by the API
- Users:
  - `ebrahim` / `Password@123` — role `app-user`
  - `baicham` / `Password@123` — roles `app-user`, `app-admin`

Workflow: configure once in the admin console, then export (`Realm settings -> Action -> Partial export` includes clients and roles but NOT users; use `kc.sh export` from inside the container to include users, or define users directly in the JSON). Commit the JSON; compose `--import-realm` makes the stack fully reproducible — `docker compose down -v && docker compose up` rebuilds the identical realm.

> Learning checkpoint:
> - Realm vs client: which one owns users? Which one owns the secret?
> - Realm role vs client role: where does each appear in the token (`realm_access` vs `resource_access`)?
> - Why is the audience mapper needed? Decode a token at jwt.io and find `iss`, `aud`, `exp`, `realm_access`, `preferred_username`.

### Phase 3 — Spring Boot resource server

`application.yml`:

```yaml
server:
  port: 8081
spring:
  application:
    name: poc-api
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://localhost:8080/realms/poc-realm
management:
  endpoints:
    web:
      exposure:
        include: health,info
```

That single `issuer-uri` property makes Spring fetch the discovery document, download the JWKS, and validate signature/issuer/expiry on every request. No Keycloak-specific code.

`KeycloakRoleConverter` — Keycloak puts roles in a nested claim that Spring does not read by default:

```json
{ "realm_access": { "roles": ["app-user", "app-admin"] } }
```

Implement `Converter<Jwt, Collection<GrantedAuthority>>` mapping each role to `ROLE_<role>`, wire it into a `JwtAuthenticationConverter`, and also set the principal name to `preferred_username` (default is the opaque `sub` UUID).

`SecurityConfig` (Spring Security 7 style, Lombok `@RequiredArgsConstructor`):

- `@EnableMethodSecurity` for `@PreAuthorize`
- Stateless sessions, CSRF disabled (token-based API, no cookies)
- `requestMatchers("/api/public/**", "/actuator/health").permitAll()`
- `requestMatchers("/api/admin/**").hasRole("app-admin")`
- `anyRequest().authenticated()`
- `.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(...)))`

> Learning checkpoint:
> - Trace a request: Bearer header -> `BearerTokenAuthenticationFilter` -> `JwtDecoder` (signature/issuer/expiry) -> `JwtAuthenticationConverter` (authorities) -> authorization rules.
> - Why is the session stateless and CSRF off? When would you keep CSRF on?
> - What happens if you restart Keycloak with new keys while the app is running?

### Phase 4 — REST endpoints (records + Lombok)

DTOs are records, e.g.:

```java
public record UserProfileResponse(
        String username,
        String email,
        List<String> roles,
        Map<String, Object> claims) {}
```

`UserProfileService` — `@Service @Slf4j @RequiredArgsConstructor`, builds `UserProfileResponse` from the `Jwt` principal, logs access at debug level.

Controllers (`@RestController @RequiredArgsConstructor`):

- `GET /api/public/info` — no auth, returns `InfoResponse` record
- `GET /api/user/me` — any authenticated user; inject `@AuthenticationPrincipal Jwt jwt`, delegate to `UserProfileService`. This endpoint is your token inspector — use it constantly while learning.
- `GET /api/admin/dashboard` — `@PreAuthorize("hasRole('app-admin')")`, returns `DashboardResponse` record

### Phase 5 — Testing

Manual flow (scripted in `Makefile` and documented in README):

```bash
# Get a token as ebrahim (app-user)
TOKEN=$(curl -s -X POST http://localhost:8080/realms/poc-realm/protocol/openid-connect/token \
  -d grant_type=password -d client_id=poc-api -d client_secret=$CLIENT_SECRET \
  -d username=ebrahim -d password=Password@123 | jq -r .access_token)

curl -i http://localhost:8081/api/public/info                                    # 200, no token
curl -i http://localhost:8081/api/user/me                                        # 401, no token
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/user/me      # 200
curl -i -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/admin/dashboard  # 403 (ebrahim)
# repeat with baicham -> /api/admin/dashboard returns 200
```

Automated: `@SpringBootTest` + `MockMvc` with `SecurityMockMvcRequestPostProcessors.jwt()` — builds synthetic JWTs in-process, so tests need no running Keycloak. Cover the full authorization matrix:

- no token -> 401 on protected endpoints, 200 on public
- token with `ROLE_app-user` -> 200 on `/api/user/me`, 403 on `/api/admin/dashboard`
- token with `ROLE_app-admin` -> 200 on `/api/admin/dashboard`
- claims propagation: `/api/user/me` echoes `preferred_username` from the test JWT

Definition of done: `docker compose up -d` brings up a healthy Keycloak with the realm imported; `./gradlew test` is green; the curl matrix above behaves exactly as listed.

### Phase 6 — Enterprise hardening notes (documented, not all implemented in POC)

- Keycloak runtime: `kc.sh build` + `start --optimized` instead of `start-dev`; TLS terminated at a reverse proxy with `KC_PROXY_HEADERS=xforwarded`; real `KC_HOSTNAME`.
- Audience validation in the app: set `spring.security.oauth2.resourceserver.jwt.audiences: poc-api` so a token minted for another service is rejected even if signed by the same realm.
- Disable the password grant (`Direct access grants`); browser users go through authorization code + PKCE, services use client credentials.
- Short access-token lifetimes (5 min) + refresh tokens; brute-force detection; password and OTP policies.
- Secrets from a vault/secret manager; rotate client secrets; never commit `.env`.
- Observability: `KC_METRICS_ENABLED: true` (Prometheus endpoint on port 9000), Spring Actuator + Micrometer on the app.
- Realm changes through exported JSON in git (or Terraform's `keycloak` provider) — never hand-edited in production consoles.

## 6. Stage 2 — React Frontend Implementation Phases

Start only when Stage 1's definition of done is met.

```mermaid
sequenceDiagram
    participant B as Browser SPA
    participant KC as Keycloak
    participant API as Spring API
    B->>KC: 1. Redirect to /auth (client_id=poc-web, PKCE challenge)
    KC->>B: 2. Login page, user authenticates
    KC->>B: 3. Redirect back with authorization code
    B->>KC: 4. POST /token (code + PKCE verifier)
    KC->>B: 5. access_token + refresh_token + id_token
    B->>API: 6. GET /api/user/me (Bearer access_token)
    API->>B: 7. 200 JSON (after offline JWT validation)
```

### Phase 7 — Backend prep: CORS

The SPA (origin `http://localhost:5173`) calls the API (origin `http://localhost:8081`), so the browser enforces CORS. In `SecurityConfig`, add a `CorsConfigurationSource` bean allowing origin `http://localhost:5173`, methods `GET/POST/PUT/DELETE`, and the `Authorization` header, and enable `.cors(withDefaults())` in the filter chain. Keep it origin-specific — `*` plus credentials is both insecure and rejected by browsers.

Verify with curl: an `OPTIONS` preflight to `/api/user/me` with `Origin: http://localhost:5173` returns the `Access-Control-Allow-Origin` header.

### Phase 8 — SPA scaffold and Keycloak bootstrap

Scaffold with Vite (`react-ts` template), add `react-router`, `@reduxjs/toolkit`, `react-redux`, `keycloak-js`.

`auth/keycloak.ts` — singleton + init guard:

- One `new Keycloak({ url, realm: 'poc-realm', clientId: 'poc-web' })` instance exported module-wide.
- `initKeycloak()` wraps `keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256', silentCheckSsoRedirectUri: window.location.origin + '/silent-check-sso.html' })` and memoizes the promise. This guard matters: React 19 StrictMode double-invokes effects in dev, and `keycloak.init()` throws if called twice. Initializing before `createRoot().render()` (in `main.tsx`) sidesteps the problem entirely and avoids a flash of logged-out UI.
- `onLoad: 'check-sso'` (not `login-required`): public pages render anonymously; login is user-initiated.
- Register `keycloak.onTokenExpired = () => keycloak.updateToken(30)` and sync Redux on `onAuthSuccess` / `onAuthLogout`.

`store/authSlice.ts` — holds `{ authenticated: boolean, username?: string, roles: string[] }`, populated from `keycloak.tokenParsed` (`preferred_username`, `realm_access.roles`). Reducers: `sessionEstablished`, `sessionCleared`. No token strings in the store — Redux DevTools serializes everything it holds.

`api/client.ts` — typed wrapper:

```typescript
async function apiFetch<T>(path: string): Promise<T> {
  if (keycloak.authenticated) await keycloak.updateToken(30); // refresh if <30s left
  const res = await fetch(`${API_BASE}${path}`, {
    headers: keycloak.token ? { Authorization: `Bearer ${keycloak.token}` } : {},
  });
  if (!res.ok) throw new ApiError(res.status);
  return res.json() as Promise<T>;
}
```

TypeScript interfaces mirror the backend records (`UserProfileResponse`, etc.) — one-to-one with Stage 1's DTOs.

### Phase 9 — Routing and role-based UI

`router.tsx` with `createBrowserRouter`:

- `/` — `Layout` (nav, login/logout buttons) with child routes
  - index: `HomePage` (public)
  - `profile`: `ProfilePage` wrapped in `RequireAuth`
  - `admin`: `AdminPage` wrapped in `RequireAuth requiredRole="app-admin"`
  - `forbidden`: `ForbiddenPage`

`RequireAuth` (wrapper component around `<Outlet/>` or children):

- Not authenticated -> call `keycloak.login({ redirectUri: window.location.href })` (full redirect to Keycloak — this is the authorization code flow, there is no in-app login form).
- Authenticated but missing `requiredRole` -> `<Navigate to="/forbidden" />`.

`RoleGate` — small component reading roles from Redux to hide/show UI elements (e.g. the Admin nav link). Teaching point to encode in the README: hiding a button is UX, not security — the API's 403 is the real enforcement, which you can prove by navigating to `/admin` directly as alice.

Logout: `keycloak.logout({ redirectUri: window.location.origin })` — observe the round-trip through Keycloak's end-session endpoint.

### Phase 10 — Frontend verification

Manual matrix (document in README):

- Anonymous: Home renders with `/api/public/info` data; Profile redirects to the Keycloak login page; Admin link hidden.
- Login as alice: Profile shows username/email/roles from `/api/user/me`; navigating to `/admin` directly lands on Forbidden (UI) and the API call returns 403 (network tab).
- Login as bob: Admin page renders `/api/admin/dashboard` data.
- Token refresh: set access token lifespan to 1 minute (exercise 2), stay on Profile, and watch `keycloak-js` silently refresh in the network tab.
- Logout: session ends in both the SPA and Keycloak (check Sessions in the admin console).

Automated: Vitest + React Testing Library with a mocked `keycloak` module — assert `RequireAuth` redirects when unauthenticated, `RoleGate` hides admin UI for alice's roles, and `apiFetch` attaches the Bearer header.

Definition of done: the manual matrix above passes end to end against the Stage 1 stack; `npm test` is green.

> Learning checkpoint:
> - Follow the full redirect dance in the network tab: `/auth?code_challenge=...` -> login -> `?code=...` -> `POST /token` with `code_verifier`. Why can't an attacker who intercepts the code use it?
> - Why is `poc-web` public while `poc-api` is confidential? What stops a malicious site from using `poc-web`'s client id? (redirect URI allowlist + PKCE + Keycloak web origins)
> - Where do the access/refresh/ID tokens physically live in the browser, and why is that safer than `localStorage`?
> - What is `silent-check-sso.html` doing in that hidden iframe?

## 7. Keycloak Concepts Cheat Sheet

- Realm — isolated tenant: its own users, clients, roles, token settings, login theme. Never use `master` for applications.
- Client — an application registered in the realm (`poc-api`). Confidential clients authenticate with a secret; public clients (SPAs, mobile) cannot keep one.
- Realm role vs client role — global to the realm vs scoped to one client. Tokens carry them in `realm_access.roles` and `resource_access.<client>.roles` respectively.
- Client scope / protocol mapper — controls what goes into the token (extra claims, audience, group membership). The audience mapper from Phase 2 is one of these.
- Access token — short-lived JWT presented to APIs. Refresh token — exchanged at the token endpoint for new access tokens. ID token — identity info for the client app (OIDC), never sent to APIs.
- Issuer URI — `http(s)://<host>/realms/<realm>`; its `/.well-known/openid-configuration` is what Spring uses to auto-discover the JWKS endpoint.
- Grant types — authorization code + PKCE (humans in browsers), client credentials (service-to-service), password/direct grant (legacy; POC testing only).
- Service account — the "user" representing a client itself in the client-credentials flow; it can hold roles like any user.

## 8. Learning Exercises (after the POC works)

Ordered roughly by difficulty; each one modifies the working system and observes the effect.

1. Token anatomy — paste an access token into jwt.io. Map every claim to where it was configured in Keycloak.
2. Token lifetime — set access token lifespan to 1 minute (Realm settings -> Tokens), get a token, wait, watch the API return 401 with an `invalid_token` error. Inspect the `WWW-Authenticate` response header.
3. Client roles — add a client role `report-viewer` on `poc-api`, assign to alice, find it under `resource_access.poc-api.roles` in the token, and extend `KeycloakRoleConverter` to map client roles too.
4. Client credentials — request a token with `grant_type=client_credentials` (no user), call `/api/user/me`, and observe what a service-account token looks like (no email, `preferred_username` is `service-account-poc-api`).
5. Refresh flow — capture the `refresh_token` from the password grant, exchange it at the token endpoint with `grant_type=refresh_token`, confirm the new access token works.
6. Audience validation — enable `spring.security.oauth2.resourceserver.jwt.audiences`, then remove the audience mapper in Keycloak and watch every request fail with 401. Re-add it.
7. Custom claim — add a hardcoded-claim protocol mapper (e.g. `department: engineering`) and surface it in `/api/user/me`.
8. Brute force — enable brute-force detection, fail alice's login 5 times, observe the lockout in the admin console (Users -> alice -> Sessions/attempts).
9. Admin automation — use `kcadm.sh` inside the container (or the Admin REST API) to create a user from the CLI, foreshadowing CI/CD-driven realm management.
10. Second resource server — clone the app as `poc-reports` on port 8082 with its own client and audience; demonstrate that a token minted for `poc-api` is rejected by `poc-reports` (this is what the `aud` claim is for).

Frontend-focused (after Stage 2):

11. PKCE inspection — break the flow on purpose: temporarily set `pkceMethod` to `undefined` and require PKCE on the `poc-web` client in Keycloak (Advanced settings); watch the token exchange fail. Restore.
12. Redirect URI attack simulation — try logging in with a tampered `redirect_uri` query param pointing at another port; Keycloak rejects it because of the allowlist.
13. Session idle timeout — set SSO Session Idle to 2 minutes, stay inactive, and observe the refresh token stop working (`updateToken` rejects, SPA drops to logged-out state).
14. Login theming — switch the realm login theme, then create a custom theme variant; this is the page your users actually see.
15. Identity brokering — add GitHub or Google as an identity provider in the realm and log in to the SPA with it, no SPA code changes required.
16. Swap the adapter — replace `keycloak-js` with `react-oidc-context` (oidc-client-ts) to prove the flow is standard OIDC, not Keycloak magic. Only `auth/` should need changes — a good test of the module boundary.

## 9. References

- Spring Security OAuth2 Resource Server docs: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html
- Spring Security testing (jwt post-processor): https://docs.spring.io/spring-security/reference/servlet/test/mockmvc/oauth2.html
- Keycloak Docker guide: https://www.keycloak.org/getting-started/getting-started-docker
- Keycloak server configuration (production): https://www.keycloak.org/server/configuration
- Keycloak realm import/export: https://www.keycloak.org/server/importExport
- Spring Boot 4.0 release notes / migration guide: https://github.com/spring-projects/spring-boot/wiki
- Lombok JDK compatibility: https://projectlombok.org/changelog (1.18.40+ for JDK 25)
- keycloak-js adapter docs: https://www.keycloak.org/securing-apps/javascript-adapter
- React Router (createBrowserRouter / data mode): https://reactrouter.com/
- Redux Toolkit: https://redux-toolkit.js.org/
- OAuth 2.0 for browser-based apps (BCP, why PKCE + no localStorage): https://datatracker.ietf.org/doc/html/draft-ietf-oauth-browser-based-apps

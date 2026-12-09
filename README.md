# User Authentication Service (Java 21 + Spring Boot 4.1.3 + Keycloak 26.8.2)

A clean, modular backend authentication and role-based authorization service built with **Java 21**, **Spring Boot 4.1.3**, and **Keycloak 26.8.2**.

Keycloak owns all user identities, password storage, session lifecycle, and OAuth2/OIDC token issuance. Spring Boot acts as a stateless OAuth2 Resource Server and thin REST facade—no custom JWT signing, no UI, and no separate application database.

---

## Table of Contents

1. [Capabilities](#capabilities)
2. [Architecture & Request Flows](#architecture--request-flows)
3. [Keycloak Configuration](#keycloak-configuration)
4. [Running Locally](#running-locally)
5. [API Reference](#api-reference)
6. [Complete Local `curl` Verification Flow](#complete-local-curl-verification-flow)
7. [Key Design Decisions](#key-design-decisions)
8. [Assumptions & Limitations](#assumptions--limitations)
9. [Running Tests](#running-tests)
10. [Deliverables Index](#deliverables-index)

---

## Capabilities

- **User Registration (`POST /api/v1/auth/register`)**: Validates input, creates enabled accounts with non-temporary passwords in Keycloak, and relies on Keycloak's realm default role (`USER`). Registration never accepts a role.
- **Login / Token Issuance (`POST /api/v1/auth/login`)**: Issues Keycloak-signed access and refresh tokens via OAuth2 Direct Access Grants (`grant_type=password`).
- **Token Refresh (`POST /api/v1/auth/refresh`)**: Exchanges a valid refresh token for a fresh token pair.
- **Logout (`POST /api/v1/auth/logout`)**: Revokes the user's Keycloak session using the refresh token (no access token required).
- **Authenticated User Info (`GET /api/v1/users/me`)**: Validates the Bearer JWT (signature, issuer, expiry, and audience) and returns user identity claims and roles.
- **Change Password (`POST /api/v1/users/me/password`)**: Verifies the authenticated user's current password with Keycloak, enforces the password complexity policy on the new password, updates it in Keycloak, and logs out active Keycloak sessions for that user.
- **Role-Based Access Control (`USER`, `ADMIN`)**: Protects `/api/v1/rbac/user` (`USER` or `ADMIN`) and `/api/v1/rbac/admin` (`ADMIN` only) using realm roles mapped from `realm_access.roles`.

---

## Architecture & Request Flows

```text
Client
  │
  ├── POST /api/v1/auth/register ──► AuthController ──► AuthService
  │                                       ├──► KeycloakOidcClient (client_credentials + scope=kc-admin-api)
  │                                       └──► KeycloakAdminClient (POST /admin/realms/auth-service/users)
  │
  ├── POST /api/v1/auth/{login,refresh,logout}
  │                                  ──► AuthController ──► AuthService ──► KeycloakOidcClient
  │                                       └──► /realms/auth-service/protocol/openid-connect/{token,logout}
  │
  └── GET /api/v1/users/me | /api/v1/rbac/{user,admin}  (Authorization: Bearer <JWT>)
                                     ──► SecurityFilterChain
                                          ├── NimbusJwtDecoder (JWKS signature + iss + exp + AudienceValidator)
                                          ├── JwtRoleConverter (realm_access.roles -> ROLE_*)
                                          └── UserController / RbacController
```

### Package Layout

- `config/`:
  - `KeycloakProperties` — validated `@ConfigurationProperties(prefix = "keycloak")` record (redacts `clientSecret` in `toString()`).
  - `RestClientConfig` — `RestClient` with 5s connect and 10s read timeouts.
  - `SecurityConfig` — stateless Spring Security filter chain, `NimbusJwtDecoder` with issuer + timestamp + `AudienceValidator`, `JwtRoleConverter`, and consistent JSON `401`/`403` handlers.
- `controller/`: `AuthController`, `UserController`, `RbacController`.
- `service/`: `AuthService`, `KeycloakOidcClient`, `KeycloakAdminClient`, `AudienceValidator`, `JwtRoleConverter`.
- `dto/`: Validated request/response records (passwords and tokens redacted in `toString()`) and `ErrorResponse`.
- `exception/`: `AuthServiceException` and `GlobalExceptionHandler`.

---

## Keycloak Configuration

Keycloak runs via [docker-compose.yml](docker-compose.yml) using `quay.io/keycloak/keycloak:26.8.2` (`start-dev --import-realm`) and automatically imports [keycloak/realm-export.json](keycloak/realm-export.json).

### What `realm-export.json` Configures

| Setting | Value / Behavior |
| :--- | :--- |
| Realm | `auth-service` (`enabled: true`, `registrationAllowed: false`, `verifyEmail: false`, `accessTokenLifespan: 300`) |
| Realm Roles | `USER` and `ADMIN` |
| Default Role | `default-roles-auth-service` (composite role including `USER`, automatically granted to every new user) |
| Confidential Client | `auth-service-client` (`secret: auth-service-local-secret`, `publicClient: false`, `directAccessGrantsEnabled: true`, `serviceAccountsEnabled: true`) |
| Audience Mapper | `oidc-audience-mapper` (`auth-service-api-audience`) adding `auth-service-api` to the `aud` claim of access tokens |
| Client Scopes | Default: `web-origins`, `acr`, `profile`, `roles`, `basic`, `email`; Optional: `address`, `phone`, `offline_access`, `microprofile-jwt`, **`kc-admin-api`** |
| Service Account | `service-account-auth-service-client` granted only `realm-management` -> `manage-users` |
| Seeded Demo Admin | Username `admin`, Password `Admin@1234`, Email `admin@example.com`, Realm Roles `["ADMIN", "USER"]` |

> **Keycloak 26.8.2 Note (RFC 9700):** Keycloak 26.8.2 enforces that tokens calling `/admin/realms/...` carry the `kc-admin-api` scope. `realm-export.json` attaches `kc-admin-api` as an **optional** client scope on `auth-service-client`, and `KeycloakOidcClient` requests `scope=kc-admin-api` only during `client_credentials` calls—not on user logins.

### Environment Variables (`application.yml`)

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `SERVER_PORT` | `8080` | Spring Boot HTTP port |
| `KEYCLOAK_BASE_URL` | `http://localhost:8180` | Keycloak base URL |
| `KEYCLOAK_REALM` | `auth-service` | Target Keycloak realm |
| `KEYCLOAK_CLIENT_ID` | `auth-service-client` | Confidential OIDC client ID |
| `KEYCLOAK_CLIENT_SECRET` | `auth-service-local-secret` | Confidential OIDC client secret |
| `KEYCLOAK_AUDIENCE` | `auth-service-api` | Expected `aud` claim validated on incoming JWTs |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/auth-service` | Expected JWT `iss` claim |
| `KEYCLOAK_JWK_SET_URI` | `http://localhost:8180/realms/auth-service/protocol/openid-connect/certs` | JWKS URI for signature verification |

---

## Running Locally

### Prerequisites

- **Java 21** (e.g., Amazon Corretto 21 or Microsoft OpenJDK 21)
- **Docker** with Docker Compose

*(The included Maven Wrapper `./mvnw` downloads and runs Maven `3.9.9` automatically—no global `mvn` install is required.)*

### 1. Start Keycloak

```bash
docker compose up -d --wait
```

Verify Keycloak imported the `auth-service` realm:

```bash
curl -s http://localhost:8180/realms/auth-service/.well-known/openid-configuration | head -c 300
```

### 2. Start the Spring Boot Service

If `java` is not already on your `PATH`, export `JAVA_HOME` first (for example on macOS):

```bash
export JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home"
```

Run the application:

```bash
./mvnw spring-boot:run
```

The service listens on `http://localhost:8080`.

### 3. Stop Keycloak (Optional Reset)

```bash
docker compose down
```

*(Because Keycloak runs in `start-dev` mode without an external database volume, recreating the container resets it cleanly to the seeded `realm-export.json` state.)*

---

## API Reference

### Endpoints

| Method & Path | Access | Request Body | Success Response |
| :--- | :--- | :--- | :--- |
| `POST /api/v1/auth/register` | Public | `{ "username", "email", "firstName", "lastName", "password" }` | `201 Created`: `{ "userId", "username", "email", "message" }` |
| `POST /api/v1/auth/login` | Public | `{ "username", "password" }` | `200 OK`: `{ "accessToken", "refreshToken", "tokenType", "expiresIn", "refreshExpiresIn", "scope" }` |
| `POST /api/v1/auth/refresh` | Public | `{ "refreshToken" }` | `200 OK`: `{ "accessToken", "refreshToken", "tokenType", "expiresIn", "refreshExpiresIn", "scope" }` |
| `POST /api/v1/auth/logout` | Public | `{ "refreshToken" }` | `204 No Content` |
| `GET /api/v1/users/me` | Authenticated | — | `200 OK`: `{ "subject", "username", "email", "firstName", "lastName", "roles" }` |
| `POST /api/v1/users/me/password` | Authenticated | `{ "currentPassword", "newPassword" }` | `200 OK`: `{ "message" }` |
| `GET /api/v1/rbac/user` | `USER` or `ADMIN` | — | `200 OK`: `{ "message", "username", "roles" }` |
| `GET /api/v1/rbac/admin` | `ADMIN` | — | `200 OK`: `{ "message", "username", "roles" }` |

Password policy (registration and password change): 8–128 characters, including at least 1 uppercase letter, 1 number, and 1 special character (non-whitespace).

### Validation & Error Format

All errors—Bean Validation (`400`), malformed JSON (`400`), missing/invalid/wrong-audience/expired JWT (`401`), insufficient role (`403`), duplicate registration (`409`), and Keycloak configuration/availability failures (`502`/`503`)—return one consistent JSON format:

```json
{
  "timestamp": "2026-11-29T05:40:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/v1/auth/register",
  "fieldErrors": {
    "email": "Email must be valid"
  }
}
```

(`fieldErrors` is omitted on non-validation errors.)

---

## Complete Local `curl` Verification Flow

Run these commands sequentially against live Keycloak (`:8180`) and Spring Boot (`:8080`). For convenience, an IntelliJ HTTP Client file is also provided in [requests/auth-service.http](requests/auth-service.http).

### 1. Register a New User (`201 Created`)

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "email": "alice@example.com",
    "firstName": "Alice",
    "lastName": "Smith",
    "password": "Password@123"
  }'
```

### 2. Verify Duplicate Registration Error (`409 Conflict`)

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "email": "alice@example.com",
    "firstName": "Alice",
    "lastName": "Smith",
    "password": "Password@123"
  }'
```

### 3. Verify Input Validation (`400 Bad Request`)

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "a",
    "email": "bad-email",
    "firstName": "",
    "lastName": "",
    "password": "123"
  }'
```

### 4. Verify Bad User Credentials (`401 Unauthorized`)

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "password": "WrongPassword"
  }'
```

### 5. Login as Registered User & Capture Tokens (`200 OK`)

```bash
LOGIN_JSON=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice",
    "password": "Password@123"
  }')

echo "$LOGIN_JSON"

USER_ACCESS_TOKEN=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["accessToken"])' <<< "$LOGIN_JSON")
USER_REFRESH_TOKEN=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["refreshToken"])' <<< "$LOGIN_JSON")
```

### 6. Verify Unauthenticated Request Fails (`401 Unauthorized`)

```bash
curl -i http://localhost:8080/api/v1/users/me
```

### 7. Call `/me` as Authenticated `USER` (`200 OK`)

```bash
curl -i http://localhost:8080/api/v1/users/me \
  -H "Authorization: Bearer $USER_ACCESS_TOKEN"
```

### 8. Verify RBAC as `USER` (`200` on `/user`, `403` on `/admin`)

```bash
# Allowed (200 OK)
curl -i http://localhost:8080/api/v1/rbac/user \
  -H "Authorization: Bearer $USER_ACCESS_TOKEN"

# Denied (403 Forbidden)
curl -i http://localhost:8080/api/v1/rbac/admin \
  -H "Authorization: Bearer $USER_ACCESS_TOKEN"
```

### 9. Refresh Tokens (`200 OK`)

```bash
REFRESH_JSON=$(curl -s -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\": \"$USER_REFRESH_TOKEN\"}")

echo "$REFRESH_JSON"

NEW_REFRESH_TOKEN=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["refreshToken"])' <<< "$REFRESH_JSON")
```

### 10. Logout Without Access Token (`204 No Content`) & Verify Refresh Fails (`401`)

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/logout \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\": \"$NEW_REFRESH_TOKEN\"}"

# Subsequent refresh with revoked token fails (401 Unauthorized)
curl -i -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\": \"$NEW_REFRESH_TOKEN\"}"
```

### 11. Login as Seeded `ADMIN` & Verify Admin RBAC (`200 OK`)

```bash
ADMIN_LOGIN_JSON=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "admin",
    "password": "Admin@1234"
  }')

ADMIN_ACCESS_TOKEN=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["accessToken"])' <<< "$ADMIN_LOGIN_JSON")

curl -i http://localhost:8080/api/v1/rbac/user \
  -H "Authorization: Bearer $ADMIN_ACCESS_TOKEN"

curl -i http://localhost:8080/api/v1/rbac/admin \
  -H "Authorization: Bearer $ADMIN_ACCESS_TOKEN"
```

### 12. Change Password (`POST /api/v1/users/me/password`) & Verify Session Logout

```bash
# Re-login as alice to get a fresh access/refresh token pair
ALICE_TOKENS=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"Password@123"}')
ALICE_ACCESS=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["accessToken"])' <<< "$ALICE_TOKENS")
ALICE_REFRESH=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["refreshToken"])' <<< "$ALICE_TOKENS")

# Change password (re-authenticates currentPassword, updates password, logs out sessions)
curl -i -X POST http://localhost:8080/api/v1/users/me/password \
  -H "Authorization: Bearer $ALICE_ACCESS" \
  -H "Content-Type: application/json" \
  -d '{
    "currentPassword": "Password@123",
    "newPassword": "NewPassword@456"
  }'

# Previous refresh token is now invalid (401 Unauthorized)
curl -i -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\": \"$ALICE_REFRESH\"}"

# Login succeeds with the new password (200 OK)
curl -i -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"NewPassword@456"}'
```

---

## Key Design Decisions

1. **Keycloak Owns Identity & Tokens**: Spring Boot never creates, signs, or stores passwords or JWTs. All tokens are issued by Keycloak and validated using Keycloak's JWKS endpoint.
2. **Strict JWT Validation**: `SecurityConfig` configures `NimbusJwtDecoder` with `JwtValidators.createDefaultWithIssuer(issuerUri)` (validating `iss`, `exp`, `nbf`, and RS256 signature via JWKS) plus `AudienceValidator` checking that `aud` contains `auth-service-api` (injected by `oidc-audience-mapper`).
3. **Least-Privilege Service Account & Default `USER` Role**: `USER` is configured as a realm default role in Keycloak, so registration never accepts or sets a role and the service account only needs `realm-management:manage-users` (plus `scope=kc-admin-api` for Keycloak 26.8.2).
4. **Simple Concrete Components with `RestClient`**: Avoids unnecessary service interfaces and avoids pulling legacy JAX-RS/RESTEasy `keycloak-admin-client` transitive dependencies into Spring Boot 4.1.3.
5. **Spring Security 7 Authority Filtering**: Spring Security 7 adds `FACTOR_BEARER` to `Authentication.getAuthorities()`. `JwtRoleConverter.extractRoleNames` explicitly filters for `ROLE_*` authorities so non-role factor authorities are excluded from `/me` and `/rbac/*` responses.
6. **Clear Separation of Client vs. Server Errors & Secret Hygiene**: Upstream configuration errors (`invalid_client`, `unauthorized_client`, `invalid_scope`, Admin API `401`/`403`) map to `502 Bad Gateway`—never `401 Invalid username or password`. DTOs and properties redact passwords, tokens, and `clientSecret` in `toString()`, and logging excludes sensitive values.

---

## Assumptions & Limitations

- **Direct Access Grants (ROPC) Trade-off**: Because this assignment specifies an API-only backend with no UI, `POST /api/v1/auth/login` uses OAuth2 Resource Owner Password Credentials (`grant_type=password`). ROPC is legacy in OAuth 2.1 and **not recommended for production** user-facing applications (which should use Authorization Code + PKCE).
- **Stateless Access Token Lifetime on Logout**: `POST /api/v1/auth/logout` revokes the refresh token and terminates the Keycloak session, preventing further token refreshes. Because JWT validation is stateless, an already-issued access token remains valid until its short `exp` expires (`300` seconds in `realm-export.json`). If immediate access-token revocation is required, add token introspection or a revocation check.
- **Email Verification Out of Scope**: `verifyEmail` is `false` in `realm-export.json` and users are created with `enabled: true` and `temporary: false` so registered users can authenticate immediately without SMTP configuration.
- **Local Development Keycloak Mode**: `docker-compose.yml` uses Keycloak `start-dev` with its embedded H2 database. Production deployments should use HTTPS/TLS, external PostgreSQL, and hardened credentials.

---

## Running Tests

```bash
./mvnw test
```

The test suite covers:
- `AudienceValidatorTest` — valid audience, missing audience, absent `aud` claim.
- `JwtRoleConverterTest` — `realm_access.roles` to `ROLE_*` mapping, edge cases.
- `KeycloakOidcClientTest` — token mapping, `401` invalid credentials vs. `502` client/config errors, `scope=kc-admin-api`, refresh, logout.
- `AuthServiceTest` — change-password orchestration order, rejection on bad current password, same-password rejection, missing identity claims.
- `KeycloakAdminClientTest` — enabled/non-temporary user payload without roles, password reset, admin user logout, `409`, `400`, `404`, `403` -> `502`.
- `AuthControllerTest` — `@WebMvcTest` validation (`400` + `fieldErrors`), `201`, `409`, `200`/`401`, `204` logout without access token.
- `UserAndRbacSecurityTest` — `@WebMvcTest` with signed RSA JWTs verifying `401` (missing token, untrusted signature, wrong issuer, expired token, wrong audience), `200` on `/me` & `/rbac/user`, `403` on `/rbac/admin` for `USER`, and `200` on `/rbac/admin` for `ADMIN`.

---

## Deliverables Index

- [pom.xml](pom.xml) & [mvnw](mvnw) — Spring Boot `4.1.3` / Java `21` build configuration
- [docker-compose.yml](docker-compose.yml) — Keycloak `26.8.2` local container setup
- [keycloak/realm-export.json](keycloak/realm-export.json) — auto-imported realm, roles, audience mapper, service account, seeded `admin`
- [requests/auth-service.http](requests/auth-service.http) — sample HTTP requests collection
- [AI_USAGE.md](AI_USAGE.md) — exact prompts, changes, decisions, and observed verification results
- [prompt.md](prompt.md) — chronological prompt log

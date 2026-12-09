# AI Usage Log

This file records the exact user prompts, changes made, user decisions, and observed verification results for this repository.

---

## Exact User Prompts

### Prompt 1

```text
You are helping me with a take-home backend assignment: an authentication service. 
Rules:
- Keycloak manages users, passwords and tokens. No custom JWT creation.
- Keep the design simple. No UI, no application database, no microservices.
- Do only the task I give. Don't add features.
- If a requirement is unclear, ask, or state your assumption.
- If you're unsure whether an API or config works in these versions, say so.
- Never say code was tested unless you actually ran it.

Note: Paste all the prompts in prompt.md file for reference.

Read the Backend Engineering Assignment requirements present inside '/user-auth-service/problem_statement' path. Propose a clean, modular Java + Spring Boot + Keycloak architecture covering: (1) user registration, (2) login/token issuance, (3) refresh & logout, (4) /me authenticated user info, and (5) RBAC with USER and ADMIN roles. Include a Docker Compose setup for Keycloak, validation/error handling strategy, unit/integration test plan, and all required deliverables. Output an implementation plan and task checklist first—do not write application files yet.
```

### Prompt 2

```text
The plan is mostly approved. Update it with these changes:

1. Use Java 21, Spring Boot 4.1.3 with Boot 4 compatible dependencies, and a pinned, patched Keycloak version.
2. Keycloak manages users and tokens. Use Spring's resource server to validate signature, issuer, expiry and audience. Add the audience mapper and map realm roles to Spring authorities.
3. Make USER a realm default role. Never accept a role at registration. Give the service account only the permissions it needs. Seed one demo ADMIN.
4. Require username, email, first name, last name and password. Create enabled users with non-temporary passwords. Email verification is out of scope.
5. Use Direct Access Grants because this is API-only, and document that it isn't recommended for production.
6. Logout takes a refresh token and needs no access token. Document that an issued access token may work until it expires.
7. Validate input and handle errors with one consistent format. Don't report server configuration errors as bad user credentials. Never log passwords, tokens or secrets.
8. Keep the code simple: no unnecessary interfaces or abstractions.
9. Add focused unit and Spring security tests, including role mapping, audience validation, 401 and 403. Give me curl commands to check the full flow manually against real Keycloak.
10. Create AI_USAGE.md with my exact prompts, your changes, my decisions and verification results. Don't invent prompts, reviews or results.
11. Deliver Docker Compose, realm import, README with run steps, Keycloak setup, architecture, decisions, assumptions and limitations, sample requests, and AI_USAGE.md.

First show only the changes to the plan. After I approve, implement one milestone at a time. After each, run the checks, report actual results and stop for my review. If something can't run, say so.
```

### Prompt 3

```text
Now, start with Milestone 1. 
```

### Prompt 4

```text
I don't able to see AI_USAGE.md file.
Create AI_USAGE.md with my exact prompts, your changes, my decisions and verification results. Don't invent prompts, reviews or results.
```

### Prompt 5

```text
I verified milestone 1, proceed with milestone 2 now.
```

### Prompt 6

```text
Milestone 2 is not complete: only syntax checks passed. Don't start Milestone 3.
I have setup Docker,  run the live Milestone 2 checks.
```

### Prompt 7

```text
I reviewed your Milestone 2 report and approve it. Start Milestone 3.
```

### Prompt 8

```text
I reviewed changes and checked unit tests. Now, proceed with milestone 4.
```

### Prompt 9

```text
Reviewed code. Proceed with Milestone 5.
```

### Prompt 10

```text
I reviewed code and unit tests. Proceed with Milestone 6. Don't forget to include following as well.

1. Properly document everything about project to understand easily.
2. Instructions to run the application locally.
3. Keycloak configuration required to run the solution.
4. API documentation or a collection of sample API requests.
5. A brief explanation of the architecture and key design decisions.
6. Every CURL to run and test from local machine.
```

## Prompt 11

```text
I verified CURLs from postman. Now, check the requirement document (Backend Engineering Assignment pdf) and reverify if everything is covered properly.
```

## Prompt 12

```text
So, one change in password policy. I want password to have 1 uppearcase, 1 Numeric and 1 special charater atleast. Do changes in '/register' API for password validation.
```

## Prompt 13

```text
I want 1 more API to support user to change his/her password in our system. Create change password API, do authencation before update password,  and logout user once password is successfully changed.
```

---

## User Decisions

1. **Identity & Tokens**: Keycloak manages users, passwords, and tokens; no custom JWT creation.
2. **Scope & Simplicity**: No UI, no application database, no microservices, no unnecessary interfaces or abstractions, and no extra unrequested features.
3. **Versions**: Java 21, Spring Boot 4.1.3 with Boot 4 compatible modular dependencies, and a pinned, patched Keycloak version (`quay.io/keycloak/keycloak:26.8.2` selected in the plan).
4. **JWT Validation & Authorities**: Spring Resource Server validates signature, issuer, expiry, and audience; Keycloak client uses an audience mapper; realm roles map to Spring authorities.
5. **Registration & Roles**:
   - `USER` is a realm default role; registration never accepts a role.
   - Required fields: `username`, `email`, `firstName`, `lastName`, `password`.
   - Password policy on `/register`: 8–128 characters, at least 1 uppercase letter, 1 numeric character, and 1 special character.
   - Registered users are created enabled with non-temporary passwords; email verification is out of scope.
   - Service account receives only the minimal permissions it needs.
   - One demo `ADMIN` user is seeded in the realm configuration.
6. **Login & Logout**:
   - API-only Direct Access Grants for login, documented as not recommended for production.
   - Logout accepts a refresh token and does not require an access token; documented that an already-issued access token may remain valid until expiration.
7. **Validation, Error Handling & Secrets**:
   - Consistent single error format across validation and error cases.
   - Server/configuration errors must not be reported as bad user credentials.
   - Never log passwords, tokens, or secrets.
8. **Execution & Reporting Workflow**: Implement one milestone at a time, run checks after each milestone, report actual results (including if something cannot run), and maintain `prompt.md` and `AI_USAGE.md`.
9. **Change Password API**: Authenticated `POST /api/v1/users/me/password` re-authenticates the user's `currentPassword` via Keycloak, enforces the password complexity policy on `newPassword`, updates the non-temporary password via Keycloak Admin REST API, and logs out the user's active Keycloak sessions via `POST /admin/realms/{realm}/users/{userId}/logout`.

---

## Changes Made

### Planning & Reference Files
- Created `prompt.md` containing Prompts 1–4.
- Created `AI_USAGE.md` (this file).

### Milestone 1 — Maven & Project Skeleton
- Created `pom.xml` targeting Spring Boot `4.1.3` (`spring-boot-starter-parent`), Java `21`, modular Boot 4 starters (`spring-boot-starter-webmvc`, `spring-boot-starter-security-oauth2-resource-server`, `spring-boot-starter-restclient`, `spring-boot-starter-validation`), and modular Boot 4 test starters (`spring-boot-starter-webmvc-test`, `spring-boot-starter-security-test`, `spring-boot-starter-restclient-test`).
- Generated Maven Wrapper files: `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties` (Maven `3.9.9`).
- Created `.gitignore` ignoring `target/`, `.mvn/wrapper/maven-wrapper.jar`, `*.iml`, `.idea/`, `.DS_Store`, `.env`, and `*.log`.
- Created `src/main/java/com/example/authservice/AuthServiceApplication.java` with `@SpringBootApplication` and `@ConfigurationPropertiesScan`.
- Created `src/main/java/com/example/authservice/config/KeycloakProperties.java` (`@Validated` `@ConfigurationProperties(prefix = "keycloak")` record with URI helpers and a custom `toString()` that redacts `clientSecret`).
- Created `src/main/resources/application.yml` configuring `server.port`, `spring.application.name`, OAuth2 resource server `issuer-uri`/`jwk-set-uri`, and `keycloak.*` properties with environment variable placeholders.

### Milestone 2 — Docker Compose & Keycloak Realm Import
- Created `docker-compose.yml` running `quay.io/keycloak/keycloak:26.8.2` (`start-dev --import-realm`), mapped on `8180:8080`, using `KC_BOOTSTRAP_ADMIN_USERNAME`/`KC_BOOTSTRAP_ADMIN_PASSWORD`, `KC_HEALTH_ENABLED="true"`, `/health/ready` healthcheck on port `9000`, and mounting `./keycloak/realm-export.json` read-only.
- Created `keycloak/realm-export.json` for realm `auth-service` (`verifyEmail: false`, `registrationAllowed: false`, `accessTokenLifespan: 300`), defining `USER` and `ADMIN` realm roles, `default-roles-auth-service` composite default role granting `USER`, confidential client `auth-service-client` (`directAccessGrantsEnabled: true`, `serviceAccountsEnabled: true`, `oidc-audience-mapper` emitting custom audience `auth-service-api` into access tokens), `service-account-auth-service-client` with only `realm-management:manage-users`, and seeded demo admin user `admin`.
- Updated `keycloak/realm-export.json` after live Keycloak `26.8.2` testing showed `401 Unauthorized` on `/admin/realms/auth-service/users` without `kc-admin-api` scope (Keycloak `26.8.2` RFC 9700 Admin REST API enforcement): added explicit `defaultClientScopes` (`web-origins`, `acr`, `profile`, `roles`, `basic`, `email`) and `optionalClientScopes` including `kc-admin-api` to `auth-service-client`.
- Updated `prompt.md` with Prompts 5 and 6.

### Milestone 3 — Security, Audience Validation & Role Mapping
- Created `src/main/java/com/example/authservice/dto/ErrorResponse.java` providing a consistent JSON error structure across validation, security (`401`/`403`), and upstream/application errors.
- Created `src/main/java/com/example/authservice/service/AudienceValidator.java` (`OAuth2TokenValidator<Jwt>`) verifying that the JWT `aud` claim contains the configured `keycloak.audience` value.
- Created `src/main/java/com/example/authservice/service/JwtRoleConverter.java` mapping `realm_access.roles` claims into `ROLE_*` Spring Security authorities.
- Created `src/main/java/com/example/authservice/config/SecurityConfig.java` configuring stateless OAuth2 Resource Server JWT validation (`NimbusJwtDecoder` with JWKS signature verification + issuer/timestamp validation + `AudienceValidator`), `JwtRoleConverter`, route authorization (`/api/v1/auth/**` public, `/api/v1/rbac/user/**` `USER`/`ADMIN`, `/api/v1/rbac/admin/**` `ADMIN`, `/api/v1/users/me` authenticated), and custom JSON `AuthenticationEntryPoint` (`401`) and `AccessDeniedHandler` (`403`) using Jackson 3 (`tools.jackson.databind.ObjectMapper`).
- Created unit tests `src/test/java/com/example/authservice/service/AudienceValidatorTest.java` and `src/test/java/com/example/authservice/service/JwtRoleConverterTest.java`.
- Updated `prompt.md` with Prompt 7.

### Milestone 4 — Registration, Auth Endpoints, `/me`, RBAC & Error Handling
- Created request/response DTO records in `src/main/java/com/example/authservice/dto/`: `RegisterRequest`, `RegisterResponse`, `LoginRequest`, `RefreshTokenRequest`, `LogoutRequest`, `TokenResponse`, `UserInfoResponse`, and `RbacResponse` (with `toString()` redacting passwords and tokens).
- Created `src/main/java/com/example/authservice/exception/AuthServiceException.java` and `GlobalExceptionHandler.java` (`@RestControllerAdvice`) returning consistent `ErrorResponse` payloads across Bean Validation (`400`), malformed JSON (`400`), method errors (`405`), auth/Keycloak errors, and unexpected exceptions (`500`).
- Created `src/main/java/com/example/authservice/config/RestClientConfig.java` configuring `RestClient` with explicit connect (`5s`) and read (`10s`) timeouts.
- Created `src/main/java/com/example/authservice/service/KeycloakOidcClient.java` (handling Direct Access Grant login, refresh, logout, and `client_credentials` with `scope=kc-admin-api`, separating client/server config errors as `502`/`503` from user `401` errors without logging secrets or tokens) and `KeycloakAdminClient.java` (creating enabled users with non-temporary passwords and mapping `409`/`400` vs `401`/`403` admin auth errors to `502`).
- Created `src/main/java/com/example/authservice/service/AuthService.java` (concrete service orchestrating registration, login, refresh, and logout).
- Updated `JwtRoleConverter.java` with `extractRoleNames(Authentication)` helper and created `AuthController.java` (`/api/v1/auth/{register,login,refresh,logout}`), `UserController.java` (`/api/v1/users/me`), and `RbacController.java` (`/api/v1/rbac/{user,admin}`).
- Updated `prompt.md` with Prompt 8.

### Milestone 5 — Focused Test Suite
- Created `src/test/java/com/example/authservice/service/KeycloakOidcClientTest.java` (7 tests using `MockRestServiceServer`: password grant, `invalid_grant` -> `401`, `invalid_client` and `unauthorized_client` -> `502` rather than `401`, `client_credentials` with `scope=kc-admin-api` config error -> `502`, refresh `invalid_grant` -> `401`, logout `204` and server `500` -> `502`).
- Created `src/test/java/com/example/authservice/service/KeycloakAdminClientTest.java` (4 tests using `MockRestServiceServer`: enabled/non-temporary user payload without `realmRoles` + `Location` extraction, `409` conflict, `400` policy error, `403` admin auth error -> `502`).
- Created `src/test/java/com/example/authservice/controller/AuthControllerTest.java` (5 `@WebMvcTest` tests: `201` register, `400` validation with `fieldErrors`, `409` duplicate user, `200`/`401` login, `204` logout without access token).
- Created `src/test/java/com/example/authservice/controller/UserAndRbacSecurityTest.java` (7 `@WebMvcTest` tests with RSA-signed JWTs and `AudienceValidator`: `401` on missing token, untrusted signature, wrong issuer, expired token, and wrong audience; `200` on `/api/v1/users/me` and `/api/v1/rbac/user` for `USER`; `403` on `/api/v1/rbac/admin` for `USER`; `200` on `/api/v1/rbac/user` and `/api/v1/rbac/admin` for `ADMIN`).
- Fixed `JwtRoleConverter.extractRoleNames(Authentication)` to filter only `ROLE_*`-prefixed authorities after the first test run revealed Spring Security `7.1.3` adds `FACTOR_BEARER` to `Authentication.getAuthorities()`.
- Updated `pom.xml` to configure `maven-dependency-plugin:properties` and `maven-surefire-plugin` with `-javaagent:${net.bytebuddy:byte-buddy-agent:jar}` so Mockito runs cleanly on Java `21` without self-attach failures.
- Updated `prompt.md` with Prompt 9.

### Milestone 6 — Documentation, Sample Requests, Live E2E Verification & `AI_USAGE.md`
- Created `README.md` covering project capabilities, architecture and request flows, Keycloak `26.8.2` configuration, local setup and run instructions, API reference, consistent error schema, complete end-to-end local `curl` commands, key design decisions, assumptions and limitations, test coverage, and deliverables index.
- Created `requests/auth-service.http` containing an IntelliJ HTTP Client request collection covering the full auth, `/me`, and RBAC lifecycle.
- Updated `prompt.md` with Prompt 10 and updated `AI_USAGE.md`.

### Password Policy Update (`/register`)
- Updated `src/main/java/com/example/authservice/dto/RegisterRequest.java` to add `@Pattern(regexp = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).+$")` on `password`, enforcing at least 1 uppercase letter, 1 number, and 1 non-whitespace special character alongside the 8–128 length rule.
- Added parameterized test `registerReturns400WhenPasswordViolatesComplexityPolicy` in `src/test/java/com/example/authservice/controller/AuthControllerTest.java` covering missing uppercase, missing number, missing special character, and whitespace-only separator cases.
- Documented the registration password policy in `README.md`.
- Updated `prompt.md` with Prompts 11 and 12 and updated `AI_USAGE.md`.

### Change Password API (`/api/v1/users/me/password`)
- Extracted shared password constraints into `src/main/java/com/example/authservice/dto/PasswordPolicy.java` and updated `RegisterRequest.java` to reuse them.
- Created `src/main/java/com/example/authservice/dto/ChangePasswordRequest.java` (redacting `currentPassword` and `newPassword` in `toString()`) and `MessageResponse.java`.
- Added `adminUserResetPasswordUri` and `adminUserLogoutUri` helpers to `KeycloakProperties.java` using `UriComponentsBuilder`.
- Updated `SecurityConfig.java` route rule from `/api/v1/users/me` to `/api/v1/users/me/**`.
- Added `resetPassword` and `logoutUser` (with shared error-translation helper `executeAdminCall`) to `KeycloakAdminClient.java`.
- Added `changePassword` to `AuthService.java` (validating subject/username and different new password, verifying `currentPassword` via `KeycloakOidcClient.issueTokensWithPassword`, resetting password, and logging out user sessions in Keycloak).
- Added `POST /api/v1/users/me/password` to `UserController.java`.
- Added `src/test/java/com/example/authservice/service/AuthServiceTest.java` (4 tests) and expanded `KeycloakAdminClientTest.java` (+2 tests) and `UserAndRbacSecurityTest.java` (+2 `@WebMvcTest` tests).
- Documented `POST /api/v1/users/me/password` in `README.md` (with `curl` commands) and `requests/auth-service.http`.
- Updated `prompt.md` with Prompt 13 and updated `AI_USAGE.md`.

---

## Verification Results

### Environment Checks
- `java -version` (default `PATH`): Failed — `Unable to locate a Java Runtime` (`JAVA_HOME` unset on shell `PATH`).
- `ls ~/Library/Java/JavaVirtualMachines`: Found `corretto-21.0.12.1` and `ms-21.0.12.1`.
- `which mvn gradle` and `docker --version`: `mvn`, `gradle`, and `docker` were not found on `PATH`. Found bundled Maven inside `/Applications/IntelliJ IDEA CE.app/Contents/plugins/maven/lib/maven3/bin/mvn`.

### Milestone 1 Checks
- `JAVA_HOME=/Users/praveensingh/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home "/Applications/IntelliJ IDEA CE.app/Contents/plugins/maven/lib/maven3/bin/mvn" -N wrapper:wrapper` (sandboxed):
  - **Result**: Failed (`exit code 1`) because the sandbox blocks network access and writes to `/Users/praveensingh/.m2/repository`.
- Same `wrapper:wrapper` command run outside sandbox:
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 7.307 s`). Generated `mvnw`, `mvnw.cmd`, and `.mvn/wrapper/maven-wrapper.properties`.
- `JAVA_HOME=/Users/praveensingh/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home ./mvnw test-compile` (outside sandbox):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 18.300 s`). Downloaded Spring Boot `4.1.3` dependencies and compiled 2 main Java source files with `javac [debug parameters release 21]`. No test files exist yet (`No sources to compile` for test sources).

### Milestone 2 Checks
- `python3 -m json.tool keycloak/realm-export.json > /dev/null`:
  - **Result**: Passed (`realm-export.json: valid JSON`).
- `ruby -ryaml -e "YAML.load_file('docker-compose.yml'); puts 'docker-compose.yml: valid YAML'"`:
  - **Result**: Passed (`docker-compose.yml: valid YAML`).
- Docker availability check (`/Applications/Docker.app/Contents/Resources/bin/docker compose version && docker info --format '{{.ServerVersion}}'`):
  - **Result**: Passed outside sandbox (`Docker Compose version v5.7.1`, Docker Engine `29.9.3`). Sandboxed run failed because `docker` was not on shell `PATH` and `~/.docker/config.json` is outside the sandbox.
- Live Keycloak startup & realm import (`docker compose up -d --wait`, recreated after adding `kc-admin-api` scope):
  - **Result**: Passed (`Container user-auth-keycloak Healthy`, `Keycloak 26.8.2 ... started`, logs confirmed `Realm 'auth-service' imported` and `Import finished successfully`).
- OIDC discovery check (`curl http://localhost:8180/realms/auth-service/.well-known/openid-configuration`):
  - **Result**: Passed outside sandbox (`HTTP_STATUS:200`, issuer `http://localhost:8180/realms/auth-service`).
- Initial live Admin API test (before adding `kc-admin-api` scope):
  - **Result**: `POST /admin/realms/auth-service/users` returned `401 Unauthorized` because Keycloak `26.8.2` requires `kc-admin-api` scope on Admin API tokens.
- Live realm flow verification after adding `kc-admin-api` optional client scope and recreating container:
  - Seeded `admin` login (`grant_type=password`): `200`, `iss=http://localhost:8180/realms/auth-service`, `aud=auth-service-api`, `realm_access.roles=['ADMIN', 'USER']`.
  - Service account token (`grant_type=client_credentials`, `scope=kc-admin-api`): `200`, `scope='email profile kc-admin-api'`, `realm-management` roles `['manage-users']`.
  - User creation via service account (`POST /admin/realms/auth-service/users`): `201 Created` (`Location` header with created user ID).
  - Duplicate user check: `409 Conflict` (`{"errorMessage":"User exists with same email"}`).
  - Newly created user login (`grant_type=password`): `200`, `aud=['auth-service-api', 'account']`, `realm_access.roles` includes `USER` via `default-roles-auth-service`.
  - Refresh token (`grant_type=refresh_token`): `200` (new access token issued).
  - Logout (`POST /protocol/openid-connect/logout` with refresh token): `204 No Content`; subsequent refresh with same token failed with `400` (`invalid_grant` / `Session not active`).
  - Cleanup of temporary `smokeuser`: `204 No Content`.

### Milestone 3 Checks
- `JAVA_HOME=/Users/praveensingh/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home ./mvnw test -o` (sandboxed):
  - **Result**: Compiled 6 main files and 2 test files, then failed during Surefire because `org.junit.platform:junit-platform-launcher:jar:6.0.3` was not yet downloaded in `~/.m2/repository` in offline mode.
- `JAVA_HOME=/Users/praveensingh/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home ./mvnw test` (outside sandbox):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 1.019 s`).
  - `AudienceValidatorTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - `JwtRoleConverterTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - Total: `Tests run: 6, Failures: 0, Errors: 0, Skipped: 0`.

### Milestone 4 Checks
- `JAVA_HOME=/Users/praveensingh/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home ./mvnw test -o` (sandboxed):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 1.358 s`). Compiled 23 main Java source files with `javac [debug parameters release 21]` and ran existing 6 unit tests (`Tests run: 6, Failures: 0, Errors: 0, Skipped: 0`). Tests specifically covering the new `RestClient` error mapping and controllers will be added in Milestone 5.

### Milestone 5 Checks
- First `./mvnw test -o` run (before fixes):
  - **Result**: Failed (`Tests run: 29, Failures: 2, Errors: 5, Skipped: 0`).
  - `AuthControllerTest` failed with `5` errors (`Could not self-attach to current VM` for Mockito inline `MockMaker` on Java `21`).
  - `UserAndRbacSecurityTest` failed `2` assertions because Spring Security `7.1.3` included `"FACTOR_BEARER"` alongside `"USER"`/`"ADMIN"` in `$.roles`.
- `./mvnw test` (outside sandbox, after fixing `JwtRoleConverter.extractRoleNames` and adding `byte-buddy-agent` Surefire config in `pom.xml`):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 5.625 s`). Downloaded `maven-dependency-plugin:3.10.0` dependencies and passed all `29` tests.
- `./mvnw test -o` (offline inside sandbox, verifying final state):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 2.334 s`).
  - `AuthControllerTest`: 5 run, 0 failures, 0 errors, 0 skipped.
  - `UserAndRbacSecurityTest`: 7 run, 0 failures, 0 errors, 0 skipped.
  - `KeycloakAdminClientTest`: 4 run, 0 failures, 0 errors, 0 skipped.
  - `AudienceValidatorTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - `JwtRoleConverterTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - `KeycloakOidcClientTest`: 7 run, 0 failures, 0 errors, 0 skipped.
  - **Total**: `Tests run: 29, Failures: 0, Errors: 0, Skipped: 0`.

### Milestone 6 Checks
- `JAVA_HOME=/Users/praveensingh/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home ./mvnw package -DskipTests` (outside sandbox):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 12.826 s`). Packaged `target/user-auth-service-0.0.1-SNAPSHOT.jar`.
- Live end-to-end `curl` verification against `java -jar target/user-auth-service-0.0.1-SNAPSHOT.jar` (`:8080`) + running Keycloak `26.8.2` (`:8180`):
  - `POST /api/v1/auth/register` (`alice_e2e`): `201 Created`.
  - Duplicate `POST /api/v1/auth/register`: `409 Conflict` (`ErrorResponse`).
  - Invalid `POST /api/v1/auth/register`: `400 Bad Request` (`ErrorResponse` with `fieldErrors`).
  - `POST /api/v1/auth/login` (wrong password): `401 Unauthorized` (`ErrorResponse`).
  - `POST /api/v1/auth/login` (`alice_e2e`): `200 OK` (`accessToken` + `refreshToken` issued).
  - `GET /api/v1/users/me` (no token): `401 Unauthorized` (`ErrorResponse`).
  - `GET /api/v1/users/me` (`USER` token): `200 OK` (returned `subject`, `username`, `email`, `firstName`, `lastName`, `roles` containing `USER`).
  - `GET /api/v1/rbac/user` (`USER` token): `200 OK`.
  - `GET /api/v1/rbac/admin` (`USER` token): `403 Forbidden` (`ErrorResponse`).
  - `POST /api/v1/auth/refresh`: `200 OK` (rotated tokens).
  - `POST /api/v1/auth/logout` (refresh token only, no `Authorization` header): `204 No Content`.
  - `POST /api/v1/auth/refresh` (with revoked refresh token): `401 Unauthorized` (`Refresh token is invalid or expired`).
  - `POST /api/v1/auth/login` (seeded `admin`) + `GET /api/v1/rbac/admin`: `200 OK` (`roles: ["ADMIN", "USER"]`).
- Secret/log check & cleanup:
  - Deleted temporary `alice_e2e` user via Keycloak Admin API (`204 No Content`).
  - Checked `/tmp/user-auth-e2e.log`: `No secrets/tokens found in Spring Boot log`.
- Final `./mvnw test -o` (offline inside sandbox):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 2.490 s`, `Tests run: 29, Failures: 0, Errors: 0, Skipped: 0`).

### Assignment Re-verification Checks
- `git status -s` & `git log -n 1`:
  - **Result**: All source, config, test, and documentation files exist in the working tree; branch `main` currently has no commits yet (`fatal: your current branch 'main' does not have any commits yet`). Commit and push are needed before sharing the Git repository deliverable.

### Password Policy Update Checks
- `JAVA_HOME=/Users/praveensingh/Library/Java/JavaVirtualMachines/corretto-21.0.12.1/Contents/Home ./mvnw test -o` (offline inside sandbox):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 4.425 s`).
  - `AuthControllerTest`: 9 run, 0 failures, 0 errors, 0 skipped (includes 4 parameterized cases for password complexity validation).
  - `UserAndRbacSecurityTest`: 7 run, 0 failures, 0 errors, 0 skipped.
  - `KeycloakAdminClientTest`: 4 run, 0 failures, 0 errors, 0 skipped.
  - `AudienceValidatorTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - `JwtRoleConverterTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - `KeycloakOidcClientTest`: 7 run, 0 failures, 0 errors, 0 skipped.
  - **Total**: `Tests run: 33, Failures: 0, Errors: 0, Skipped: 0`.

### Change Password API Checks
- `docker ps` check: Docker daemon is not running (`dial unix .../docker.sock: connect: no such file or directory`), so live Keycloak execution of `/api/v1/users/me/password` (`reset-password` and `users/{id}/logout`) was not run in this environment.
- First `./mvnw test -o` run:
  - **Result**: Failed (`Tests run: 41, Failures: 1, Errors: 0, Skipped: 0`) due to a missing `verify(oidcClient).issueTokensWithPassword(...)` call before `verifyNoMoreInteractions(oidcClient)` in `AuthServiceTest.changePasswordStopsWithoutUpdatingOrLoggingOutWhenCurrentPasswordFails`.
- Second `./mvnw test -o` run (offline inside sandbox, after fixing `AuthServiceTest`):
  - **Result**: Passed (`exit code 0`, `BUILD SUCCESS`, `Total time: 3.820 s`).
  - `AuthControllerTest`: 9 run, 0 failures, 0 errors, 0 skipped.
  - `UserAndRbacSecurityTest`: 9 run, 0 failures, 0 errors, 0 skipped.
  - `KeycloakAdminClientTest`: 6 run, 0 failures, 0 errors, 0 skipped.
  - `AudienceValidatorTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - `AuthServiceTest`: 4 run, 0 failures, 0 errors, 0 skipped.
  - `JwtRoleConverterTest`: 3 run, 0 failures, 0 errors, 0 skipped.
  - `KeycloakOidcClientTest`: 7 run, 0 failures, 0 errors, 0 skipped.
  - **Total**: `Tests run: 41, Failures: 0, Errors: 0, Skipped: 0`.

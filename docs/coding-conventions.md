# Coding conventions

These rules come from the [system design RFC](architecture/system-design.md), the [backlog](backlog/README.md), and the [spike decisions](backlog/spikes.md). When a tutorial disagrees with this repository, trust Spring Security 7 and the classes on the compile classpath.

## Source of truth

1. Implement the story named in the pull request.
2. Follow the RFC for protocol, schema, Redis keys, and Spring wiring.
3. Follow [spike decisions](backlog/spikes.md) for fixtures, numbers, and formerly open choices.
4. Do not add deferred work from SPIKE-18 unless the story or a later ADR opens it.

A story is done when the acceptance criteria pass, the minimum test exists, and a local command or browser path proves the result.

## Stack

| Item | Value |
|---|---|
| Language | Java 27 |
| Framework | Spring Boot 4.2.1 |
| Security | Spring Security 7.2.1 |
| Authorization Server starter | `spring-boot-starter-security-oauth2-authorization-server` |
| Build | Gradle, one module |
| Database | PostgreSQL 16, Flyway |
| Cache | Redis 7, `maxmemory-policy noeviction` |
| Local issuer | `http://localhost:9000` |

Use `HttpSecurity.oauth2AuthorizationServer(...)`. Do not copy Spring Security 6 or Authorization Server 1.x samples. `OAuth2AuthorizationServerConfiguration.applyDefaultSecurity` is gone.

Identity Service listens on port 9000. Port 8080 is reserved for the API Gateway. Port 8081 is reserved for Orders API. The local BFF listens on 8090.

## Package layout

Keep the RFC layout. Open a package and know whether you are looking at HTTP, security wiring, or persistence.

```text
com.huylq.identityservice
├── IdentityServiceApplication.java
├── config
├── identity
│   ├── api
│   ├── domain
│   ├── persistence
│   └── service
├── rbac
├── oauth
│   ├── client
│   ├── token
│   ├── refresh
│   └── key
├── session
├── audit
└── web
```

- Put Spring `@Configuration` in `config`.
- Put Flyway scripts in `src/main/resources/db/migration`.
- Put login and consent pages in `src/main/resources/templates`.
- Add `api-gateway` and `orders-api` only in Milestone 5, as sibling folders or separate repos.

Name types after the RFC when the RFC already names them: `JpaUserDetailsService`, `JwtClaimCustomizer`, `RefreshTokenFamilyService`, `ReuseDetectingAuthorizationService`, `SigningKeyService`, `RotatingJwkSource`.

## Java style

- Use constructor injection. Do not field-inject collaborators.
- Keep classes focused. Prefer a decorator, provider, customizer, or validator over a new servlet filter.
- Inject `Clock` for expiry, lockout, and token TTL. Do not call `Instant.now()` in domain logic.
- Use `java.time` types. Store timestamps as `TIMESTAMPTZ`.
- Prefer explicit types in public APIs. `var` is fine for local variables when the type is obvious.
- Do not add Lombok on a type unless the surrounding code already uses it. The dependency is present; keep generated code out of security-sensitive types if it hides equality or logging of secrets.
- Validate request input at the boundary. Keep protocol errors in OAuth or OIDC form.

## Persistence

- Flyway owns the schema. Set `spring.jpa.hibernate.ddl-auto=validate` or `none`.
- Use Spring Authorization Server table names as-is. Change `blob` columns to `text` for PostgreSQL.
- Declare `JdbcRegisteredClientRepository`, `JdbcOAuth2AuthorizationService`, and `JdbcOAuth2AuthorizationConsentService` as beans. In-memory defaults vanish on restart.
- PostgreSQL is the source of truth for users, RBAC, clients, authorizations, keys, refresh families, and audit.
- Redis holds expiring state only: sessions later, rate limits, denylist, consumed-refresh cache.
- Authorization codes stay in PostgreSQL. Do not cache JWKS in Redis.
- Redis is never the source of truth for refresh reuse. Write `rt:consumed:*` only after the PostgreSQL transaction commits.
- Hash passwords and client secrets with Argon2id (`{argon2}`). Keep `{bcrypt}` verification. Never use `{noop}` outside a throwaway test.
- Store SHA-256 hashes of refresh tokens in family tables. Stock JDBC still stores raw bearer values in `oauth2_authorization` until SPIKE-14.

## Security wiring

- Use two filter chains. Chain 1 matches Authorization Server endpoints. Chain 2 serves `/login`, consent, and the rest of the application.
- Keep CSRF enabled on login, consent, and `POST /logout`.
- Change the session id on successful login.
- Session cookie: `HttpOnly`, `SameSite=Lax`. Set `Secure` outside the local HTTP profile.
- Require PKCE `S256`. Reject `plain` and a missing method.
- Require `state` on authorize. Require `nonce` when scope includes `openid`.
- Match non-loopback redirect URIs with exact string equality. `localhost` is not loopback. Native clients use `http://127.0.0.1`.
- Leave password grant, implicit grant, and `/oauth2/introspect` disabled.
- Keep `mobile-app` without a refresh token through Milestone 5.
- Keep `requireAuthorizationConsent=false` on the three first-party clients.
- Leave `oauth2_authorization.principal_name` as the login username. Access-token and ID-token `sub` is the user UUID, or `client_id` for client credentials.
- Drop scopes the user cannot grant. Return `invalid_scope` for unknown, malformed, or client-disallowed scopes, and when no requested scope remains.
- Rate-limit `/login` and `/oauth2/token`. Fail closed if Redis is down.
- Return one generic login error for unknown user, bad password, locked account, and disabled account.
- Do not expose OpenAPI on the IdP in early milestones, even though `springdoc` is on the classpath.

## Secrets and logs

Log `jti`, client id, and user id when a token event needs a trace.

Never log or commit:

- passwords or password hashes
- client secrets
- authorization codes
- access tokens, ID tokens, or refresh tokens
- PKCE verifiers
- private JWKs or `IDENTITY_KEY_ENCRYPTION_SECRET`

Local seed passwords and client secrets may appear in Flyway comments as local-only fixtures. Store only hashes in the database. Do not put those values in application logs, test output, or pull request text.

Never put a refresh token in a URL.

## Tests

Each story includes a failing-then-passing test.

- Use JUnit 5.
- Use Testcontainers for PostgreSQL and Redis when the story touches storage, Flyway, or Redis keys.
- Use MockMvc or the Authorization Server test support for HTTP and protocol checks.
- Freeze time with the test `Clock` when the assertion depends on expiry, `locked_until`, or TTL.
- Assert the story acceptance criteria. Do not stop at `contextLoads` once the story has real behavior.
- Keep tests deterministic. Use the SPIKE-02 fixtures and UUIDs.
- A Redis or denylist story must include the fail-closed case named in the story.

Run the suite with:

```bash
./gradlew test
```

GitHub Actions runs assemble and `./gradlew test` on every pull request commit and on pushes to `develop`.

## Git and pull requests

- Branch from `develop`.
- Keep one story, or one tightly related docs change, in one pull request.
- Write commits with the [commit conventions](commit-conventions.md). The local template is `.gitmessage`.
- Fill in [the pull request template](pull-request-template.md). GitHub loads the same text from `.github/pull_request_template.md`.
- Link the story id, RFC section, and any spike decision the change depends on.
- Do not mix a protocol change with an unrelated refactor.
- Do not commit `.env`, private keys, or local Compose volumes.

## Change checklist

Before opening a pull request:

- The story acceptance criteria are covered by tests or a named manual check.
- Schema changes are Flyway migrations.
- Security defaults that the RFC overrides are actually overridden.
- Logs and fixtures do not leak secrets.
- Docs change when behavior, fixtures, or a spike decision changes.

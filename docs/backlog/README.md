# Identity Service implementation backlog

Sources: [system design RFC](../architecture/system-design.md), architecture viewer records `arch-overview`, `seq-pkce`, `adr-refresh-rotation`, `adr-redis-revocation`, `data-storage`, `sec-jwks-rotation`, `open-public-refresh`, `sec-login-rbac`.

Stack in this repository is Spring Boot 4.2.1, Spring Security 7.2.1, Java 27. Stories use `HttpSecurity.oauth2AuthorizationServer(...)` and `spring-boot-starter-security-oauth2-authorization-server`. Tutorials written for Spring Security 6 will not compile unchanged.

Current repo state: application skeleton, `server.port=9000`, empty `docker-compose.yaml`, no Flyway scripts, no security config.

Sequence IDs below use the viewer diagrams (`seq-pkce` steps 1–13, `adr-refresh-rotation` steps 1–9) and the RFC mermaid autonumbers where they differ (`RFC §4.1 seq`, `RFC §4.2 seq`, `RFC §4.3 seq`).

Each story is sized for one commit or a small PR: code, a failing-then-passing test, and a local command or browser path that proves the result.

---

## Feature map and build order

| Feature | Name | Depends on | RFC milestone |
|---|---|---|---|
| [F-01](f-01-platform-and-storage/README.md) | Platform and storage foundation | none | 1 |
| [F-02](f-02-session-and-authentication/README.md) | Session and authentication | F-01 | 1 |
| [F-03](f-03-client-and-key-management/README.md) | Client and key management | F-01 | 2 |
| [F-04](f-04-authorization-and-pkce/README.md) | Authorization and PKCE | F-02, F-03 | 2 |
| [F-05](f-05-oidc-rbac-and-claims/README.md) | OIDC, RBAC, and claims | F-04 | 3 |
| [F-06](f-06-token-lifecycle-and-revocation/README.md) | Token lifecycle and revocation | F-04, F-05 | 4 |
| [F-07](f-07-resource-servers-key-rotation-denylist/README.md) | Resource servers, key rotation, and denylist | F-03, F-05, F-06 | 5 |

Public-client refresh, registration, consent UI, and JDBC token hashing stay out of the core milestones. Decisions for those items and the former open spikes are in [Spike decisions](spikes.md).

## Stories by feature

### [F-01 — Platform and storage foundation](f-01-platform-and-storage/README.md)

- [US-01.1 — Run PostgreSQL and Redis from Docker Compose](f-01-platform-and-storage/us-01.1-run-postgresql-and-redis-from-docker-compose.md)
- [US-01.2 — Create IAM schema and seed accounts with Flyway](f-01-platform-and-storage/us-01.2-create-iam-schema-and-seed-accounts-with-flyway.md)
- [US-01.3 — Wire JPA, Redis, and a test clock](f-01-platform-and-storage/us-01.3-wire-jpa-redis-and-a-test-clock.md)

### [F-02 — Session and authentication](f-02-session-and-authentication/README.md)

- [US-02.1 — Load users and map account status in `JpaUserDetailsService`](f-02-session-and-authentication/us-02.1-load-users-and-map-account-status-in-jpauserdetailsservice.md)
- [US-02.2 — Serve form login on the application filter chain](f-02-session-and-authentication/us-02.2-serve-form-login-on-the-application-filter-chain.md)
- [US-02.3 — Return one generic login error for every authentication failure](f-02-session-and-authentication/us-02.3-return-one-generic-login-error-for-every-authentication-failure.md)
- [US-02.4 — Rate-limit failed logins in Redis and fail closed](f-02-session-and-authentication/us-02.4-rate-limit-failed-logins-in-redis-and-fail-closed.md)
- [US-02.5 — Increment `failed_logins` after login already works](f-02-session-and-authentication/us-02.5-increment-failed-logins-after-login-already-works.md)
- [US-02.6 — Temporarily lock an account after repeated failures](f-02-session-and-authentication/us-02.6-temporarily-lock-an-account-after-repeated-failures.md)

### [F-03 — Client and key management](f-03-client-and-key-management/README.md)

- [US-03.1 — Create Authorization Server JDBC tables](f-03-client-and-key-management/us-03.1-create-authorization-server-jdbc-tables.md)
- [US-03.2 — Seed `web-bff` and `orders-worker`](f-03-client-and-key-management/us-03.2-seed-web-bff-and-orders-worker.md)
- [US-03.3 — Persist one RSA signing key and publish it after restart](f-03-client-and-key-management/us-03.3-persist-one-rsa-signing-key-and-publish-it-after-restart.md)
- [US-03.4 — Expose JWKS and OIDC discovery](f-03-client-and-key-management/us-03.4-expose-jwks-and-oidc-discovery.md)

### [F-04 — Authorization and PKCE](f-04-authorization-and-pkce/README.md)

- [US-04.1 — Split Authorization Server and application filter chains](f-04-authorization-and-pkce/us-04.1-split-authorization-server-and-application-filter-chains.md)
- [US-04.2 — Enforce S256 PKCE on `/oauth2/authorize`](f-04-authorization-and-pkce/us-04.2-enforce-s256-pkce-on-oauth2-authorize.md)
- [US-04.3 — Require `state` and exact redirect URI match](f-04-authorization-and-pkce/us-04.3-require-state-and-exact-redirect-uri-match.md)
- [US-04.4 — Issue a 60-second single-use authorization code](f-04-authorization-and-pkce/us-04.4-issue-a-60-second-single-use-authorization-code.md)
- [US-04.5 — Redeem the code with `code_verifier` and reject replay](f-04-authorization-and-pkce/us-04.5-redeem-the-code-with-code-verifier-and-reject-replay.md)
- [US-04.6 — Issue RS256 access tokens with `sub` and `aud=orders-api`](f-04-authorization-and-pkce/us-04.6-issue-rs256-access-tokens-with-sub-and-aud-orders-api.md)
- [US-04.7 — Issue client-credentials tokens for `orders-worker`](f-04-authorization-and-pkce/us-04.7-issue-client-credentials-tokens-for-orders-worker.md)
- [US-04.8 — Reject password and implicit grants](f-04-authorization-and-pkce/us-04.8-reject-password-and-implicit-grants.md)

### [F-05 — OIDC, RBAC, and claims](f-05-oidc-rbac-and-claims/README.md)

- [US-05.1 — Enable OIDC and require `nonce` on `openid` authorize](f-05-oidc-rbac-and-claims/us-05.1-enable-oidc-and-require-nonce-on-openid-authorize.md)
- [US-05.2 — Drop scopes the user cannot grant](f-05-oidc-rbac-and-claims/us-05.2-drop-scopes-the-user-cannot-grant.md)
- [US-05.3 — Serve `/userinfo` for a valid access token](f-05-oidc-rbac-and-claims/us-05.3-serve-userinfo-for-a-valid-access-token.md)
- [US-05.4 — Put `scope` on the access token after intersection](f-05-oidc-rbac-and-claims/us-05.4-put-scope-on-the-access-token-after-intersection.md)
- [US-05.5 — Seed `mobile-app` as a public PKCE client with no refresh token](f-05-oidc-rbac-and-claims/us-05.5-seed-mobile-app-as-a-public-pkce-client-with-no-refresh-token.md)

### [F-06 — Token lifecycle and revocation](f-06-token-lifecycle-and-revocation/README.md)

- [US-06.1 — Create refresh family tables and hash helpers](f-06-token-lifecycle-and-revocation/us-06.1-create-refresh-family-tables-and-hash-helpers.md)
- [US-06.2 — Open a refresh family when `web-bff` first receives a refresh token](f-06-token-lifecycle-and-revocation/us-06.2-open-a-refresh-family-when-web-bff-first-receives-a-refresh-token.md)
- [US-06.3 — Rotate refresh tokens in one PostgreSQL transaction with a row lock](f-06-token-lifecycle-and-revocation/us-06.3-rotate-refresh-tokens-in-one-postgresql-transaction-with-a-row-lock.md)
- [US-06.4 — Revoke the refresh family when a consumed token is presented](f-06-token-lifecycle-and-revocation/us-06.4-revoke-the-refresh-family-when-a-consumed-token-is-presented.md)
- [US-06.5 — Allow one winner when the same refresh token is used concurrently](f-06-token-lifecycle-and-revocation/us-06.5-allow-one-winner-when-the-same-refresh-token-is-used-concurrently.md)
- [US-06.6 — Revoke tokens through `POST /oauth2/revoke`](f-06-token-lifecycle-and-revocation/us-06.6-revoke-tokens-through-post-oauth2-revoke.md)
- [US-06.7 — End the IdP session and revoke refresh families on `POST /logout`](f-06-token-lifecycle-and-revocation/us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md)
- [US-06.8 — Rate-limit `/oauth2/token` and fail closed](f-06-token-lifecycle-and-revocation/us-06.8-rate-limit-oauth2-token-and-fail-closed.md)
- [US-06.9 — Delete expired authorization and consumed-refresh rows](f-06-token-lifecycle-and-revocation/us-06.9-delete-expired-authorization-and-consumed-refresh-rows.md)
- [US-06.10 — Enable RP-initiated logout](f-06-token-lifecycle-and-revocation/us-06.10-enable-rp-initiated-logout.md)

### [F-07 — Resource servers, key rotation, and denylist](f-07-resource-servers-key-rotation-denylist/README.md)

- [US-07.1 — Validate JWTs on Orders API with JWKS, issuer, audience, and scope](f-07-resource-servers-key-rotation-denylist/us-07.1-validate-jwts-on-orders-api-with-jwks-issuer-audience-and-scope.md)
- [US-07.2 — Put the same JWT checks on the API Gateway](f-07-resource-servers-key-rotation-denylist/us-07.2-put-the-same-jwt-checks-on-the-api-gateway.md)
- [US-07.3 — Add `roles` to access tokens and map them on the resource server](f-07-resource-servers-key-rotation-denylist/us-07.3-add-roles-to-access-tokens-and-map-them-on-the-resource-server.md)
- [US-07.4 — Rotate signing keys and keep the retiring key in JWKS](f-07-resource-servers-key-rotation-denylist/us-07.4-rotate-signing-keys-and-keep-the-retiring-key-in-jwks.md)
- [US-07.5 — Write denylist keys on logout, revoke, reuse, and code replay](f-07-resource-servers-key-rotation-denylist/us-07.5-write-denylist-keys-on-logout-revoke-reuse-and-code-replay.md)
- [US-07.6 — Check the denylist on the gateway and Orders API and fail closed](f-07-resource-servers-key-rotation-denylist/us-07.6-check-the-denylist-on-the-gateway-and-orders-api-and-fail-closed.md)

## Planning

- [Dependency and milestone order](milestones.md)
- [Spike decisions](spikes.md)

## Suggested first commit sequence

1. [US-01.1](f-01-platform-and-storage/us-01.1-run-postgresql-and-redis-from-docker-compose.md) Compose
2. [US-01.2](f-01-platform-and-storage/us-01.2-create-iam-schema-and-seed-accounts-with-flyway.md) Flyway IAM seed
3. [US-02.1](f-02-session-and-authentication/us-02.1-load-users-and-map-account-status-in-jpauserdetailsservice.md)–[US-02.4](f-02-session-and-authentication/us-02.4-rate-limit-failed-logins-in-redis-and-fail-closed.md) login
4. [US-03.1](f-03-client-and-key-management/us-03.1-create-authorization-server-jdbc-tables.md)–[US-03.4](f-03-client-and-key-management/us-03.4-expose-jwks-and-oidc-discovery.md) clients, key, JWKS
5. [US-04.1](f-04-authorization-and-pkce/us-04.1-split-authorization-server-and-application-filter-chains.md)–[US-04.8](f-04-authorization-and-pkce/us-04.8-reject-password-and-implicit-grants.md) PKCE and client credentials

Start with Milestone 1: Compose, port 9000, Flyway, seeded users, and one successful form login with the filter TRACE log open.

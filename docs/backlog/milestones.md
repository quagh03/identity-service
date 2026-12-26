[Backlog](README.md) · [Spikes](spikes.md)

# Dependency and milestone order

### Milestone 1 — Skeleton, schema, form login

Order: [US-01.1](f-01-platform-and-storage/us-01.1-run-postgresql-and-redis-from-docker-compose.md) → [US-01.2](f-01-platform-and-storage/us-01.2-create-iam-schema-and-seed-accounts-with-flyway.md) → [US-01.3](f-01-platform-and-storage/us-01.3-wire-jpa-redis-and-a-test-clock.md) → [US-02.1](f-02-session-and-authentication/us-02.1-load-users-and-map-account-status-in-jpauserdetailsservice.md) → [US-02.2](f-02-session-and-authentication/us-02.2-serve-form-login-on-the-application-filter-chain.md) → [US-02.3](f-02-session-and-authentication/us-02.3-return-one-generic-login-error-for-every-authentication-failure.md) → [US-02.4](f-02-session-and-authentication/us-02.4-rate-limit-failed-logins-in-redis-and-fail-closed.md) → [US-02.5](f-02-session-and-authentication/us-02.5-increment-failed-logins-after-login-already-works.md) → [US-02.6](f-02-session-and-authentication/us-02.6-temporarily-lock-an-account-after-repeated-failures.md)

Done when a seeded `ACTIVE` user can log in, a `LOCKED` user cannot, ten consecutive failures set `locked_until`, the session cookie is set, login failures are generic, Redis rate limits fail closed, and the Security TRACE log for one login is readable.

### Milestone 2 — Authorization Server core

Order: [US-03.1](f-03-client-and-key-management/us-03.1-create-authorization-server-jdbc-tables.md) → [US-03.2](f-03-client-and-key-management/us-03.2-seed-web-bff-and-orders-worker.md) → [US-03.3](f-03-client-and-key-management/us-03.3-persist-one-rsa-signing-key-and-publish-it-after-restart.md) → [US-03.4](f-03-client-and-key-management/us-03.4-expose-jwks-and-oidc-discovery.md) → [US-04.1](f-04-authorization-and-pkce/us-04.1-split-authorization-server-and-application-filter-chains.md) → [US-04.2](f-04-authorization-and-pkce/us-04.2-enforce-s256-pkce-on-oauth2-authorize.md) → [US-04.3](f-04-authorization-and-pkce/us-04.3-require-state-and-exact-redirect-uri-match.md) → [US-04.4](f-04-authorization-and-pkce/us-04.4-issue-a-60-second-single-use-authorization-code.md) → [US-04.5](f-04-authorization-and-pkce/us-04.5-redeem-the-code-with-code-verifier-and-reject-replay.md) → [US-04.6](f-04-authorization-and-pkce/us-04.6-issue-rs256-access-tokens-with-sub-and-aud-orders-api.md) → [US-04.7](f-04-authorization-and-pkce/us-04.7-issue-client-credentials-tokens-for-orders-worker.md) → [US-04.8](f-04-authorization-and-pkce/us-04.8-reject-password-and-implicit-grants.md)

Done when browser login through `/oauth2/authorize` returns a code, authorize without `state` or PKCE fails, token exchange with the verifier returns a JWT with `aud=orders-api`, `orders-worker` gets a client-credentials token, `GET /oauth2/jwks` returns the public key, and a token request without PKCE fails.

### Milestone 3 — OIDC, RBAC claims

Order: [US-05.1](f-05-oidc-rbac-and-claims/us-05.1-enable-oidc-and-require-nonce-on-openid-authorize.md) → [US-05.2](f-05-oidc-rbac-and-claims/us-05.2-drop-scopes-the-user-cannot-grant.md) → [US-05.3](f-05-oidc-rbac-and-claims/us-05.3-serve-userinfo-for-a-valid-access-token.md) → [US-05.4](f-05-oidc-rbac-and-claims/us-05.4-put-scope-on-the-access-token-after-intersection.md) → [US-05.5](f-05-oidc-rbac-and-claims/us-05.5-seed-mobile-app-as-a-public-pkce-client-with-no-refresh-token.md)

Done when the ID token contains `sub` and `nonce`, `/userinfo` returns the profile for a valid access token, a user without `orders.write` cannot receive that scope, and `mobile-app` receives an access token and no refresh token.

### Milestone 4 — Rotation, reuse detection, logout

Order: [US-06.1](f-06-token-lifecycle-and-revocation/us-06.1-create-refresh-family-tables-and-hash-helpers.md) → [US-06.2](f-06-token-lifecycle-and-revocation/us-06.2-open-a-refresh-family-when-web-bff-first-receives-a-refresh-token.md) → [US-06.3](f-06-token-lifecycle-and-revocation/us-06.3-rotate-refresh-tokens-in-one-postgresql-transaction-with-a-row-lock.md) → [US-06.4](f-06-token-lifecycle-and-revocation/us-06.4-revoke-the-refresh-family-when-a-consumed-token-is-presented.md) → [US-06.5](f-06-token-lifecycle-and-revocation/us-06.5-allow-one-winner-when-the-same-refresh-token-is-used-concurrently.md) → [US-06.6](f-06-token-lifecycle-and-revocation/us-06.6-revoke-tokens-through-post-oauth2-revoke.md) → [US-06.7](f-06-token-lifecycle-and-revocation/us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md) → [US-06.8](f-06-token-lifecycle-and-revocation/us-06.8-rate-limit-oauth2-token-and-fail-closed.md) → [US-06.9](f-06-token-lifecycle-and-revocation/us-06.9-delete-expired-authorization-and-consumed-refresh-rows.md) → [US-06.10](f-06-token-lifecycle-and-revocation/us-06.10-enable-rp-initiated-logout.md) → [US-07.5](f-07-resource-servers-key-rotation-denylist/us-07.5-write-denylist-keys-on-logout-revoke-reuse-and-code-replay.md) (writes only)

Done when refresh returns a new refresh token, replay of the previous refresh token revokes the family, two concurrent refreshes of the same token produce one winner, logout prevents refresh, and a still-unexpired access token remains valid until `exp` unless a denylist verifier is already running.

### Milestone 5 — Gateway, resource server, rotation, denylist

Order: [US-07.1](f-07-resource-servers-key-rotation-denylist/us-07.1-validate-jwts-on-orders-api-with-jwks-issuer-audience-and-scope.md) → [US-07.2](f-07-resource-servers-key-rotation-denylist/us-07.2-put-the-same-jwt-checks-on-the-api-gateway.md) → [US-07.3](f-07-resource-servers-key-rotation-denylist/us-07.3-add-roles-to-access-tokens-and-map-them-on-the-resource-server.md) → [US-07.4](f-07-resource-servers-key-rotation-denylist/us-07.4-rotate-signing-keys-and-keep-the-retiring-key-in-jwks.md) → [US-07.6](f-07-resource-servers-key-rotation-denylist/us-07.6-check-the-denylist-on-the-gateway-and-orders-api-and-fail-closed.md)

Done when a valid user token can call Orders through the gateway, an expired token gets 401, a token missing the scope gets 403, a token with the wrong audience gets 401, a denylisted token gets 401 on Orders even if the gateway is bypassed, and a token signed by a retired key fails after that key leaves JWKS.

---

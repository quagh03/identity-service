[Backlog](README.md) · [Milestones](milestones.md)

# Spike decisions

Resolved 2026-12-26 against the [system design RFC](../architecture/system-design.md), OAuth 2.1 draft, [RFC 9700](https://www.rfc-editor.org/info/rfc9700/), [RFC 8252](https://www.rfc-editor.org/info/rfc8252/), OpenID Connect Core 1.0, OpenID Connect RP-Initiated Logout 1.0, NIST SP 800-63B-4, OWASP ASVS 5.0, and Spring Security 7.2.1.

Where a standard and the RFC already agree, the decision keeps the RFC. Where the RFC left a number or a fixture unnamed, the decision fills that gap.

| ID | Decision | Unblocks |
|---|---|---|
| SPIKE-01 | Keep `mobile-app` without refresh tokens through Milestone 5. | [US-05.5](f-05-oidc-rbac-and-claims/us-05.5-seed-mobile-app-as-a-public-pkce-client-with-no-refresh-token.md) |
| SPIKE-02 | Use the local fixtures in this document. Hash secrets with Argon2id. | [US-01.2](f-01-platform-and-storage/us-01.2-create-iam-schema-and-seed-accounts-with-flyway.md), [US-03.2](f-03-client-and-key-management/us-03.2-seed-web-bff-and-orders-worker.md), [US-05.5](f-05-oidc-rbac-and-claims/us-05.5-seed-mobile-app-as-a-public-pkce-client-with-no-refresh-token.md) |
| SPIKE-03 | Enable RP-initiated logout after [US-06.7](f-06-token-lifecycle-and-revocation/us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md), with exact post-logout URI match. | Follow-up [US-06.10](f-06-token-lifecycle-and-revocation/us-06.10-enable-rp-initiated-logout.md) |
| SPIKE-04 | After 10 consecutive failures, set `locked_until` for 15 minutes. Auto-unlock. Keep `LOCKED` as a manual status. | Follow-up [US-02.6](f-02-session-and-authentication/us-02.6-temporarily-lock-an-account-after-repeated-failures.md) |
| SPIKE-05 | 60 token requests per `client_id` per minute, plus 20 unauthenticated requests per IP per minute. | [US-06.8](f-06-token-lifecycle-and-revocation/us-06.8-rate-limit-oauth2-token-and-fail-closed.md) |
| SPIKE-06 | Successful login clears `rl:login:user:{username}` and leaves `rl:login:{ip}`. | [US-02.4](f-02-session-and-authentication/us-02.4-rate-limit-failed-logins-in-redis-and-fail-closed.md) |
| SPIKE-07 | Keep the Spring resource-server JWKS cache at 5 minutes. `retire_after` overlap is 36 minutes. | [US-07.4](f-07-resource-servers-key-rotation-denylist/us-07.4-rotate-signing-keys-and-keep-the-retiring-key-in-jwks.md) |
| SPIKE-08 | Userinfo returns `sub` always, `preferred_username` with `profile`, and `email` with `email`. | [US-05.3](f-05-oidc-rbac-and-claims/us-05.3-serve-userinfo-for-a-valid-access-token.md) |
| SPIKE-09 | `POST /logout` revokes every refresh family for that user. `/oauth2/revoke` revokes only the presented token's family. | [US-06.7](f-06-token-lifecycle-and-revocation/us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md) |
| SPIKE-10 | Wrap `private_jwk_enc` with AES-256-GCM before any shared environment. | First deploy beyond the laptop |
| SPIKE-11 | Keep `requireAuthorizationConsent=false` for the three first-party clients. Build consent only if a client sets the flag true. | Only if that flag changes |
| SPIKE-12 | Leave `oauth2_authorization.principal_name` as `username`. Token `sub` stays the user UUID. | [US-04.4](f-04-authorization-and-pkce/us-04.4-issue-a-60-second-single-use-authorization-code.md), [US-04.6](f-04-authorization-and-pkce/us-04.6-issue-rs256-access-tokens-with-sub-and-aud-orders-api.md) |
| SPIKE-13 | Drop scopes the user cannot grant. Return `invalid_scope` only for unknown, malformed, or client-disallowed scopes, or when no requested scope remains. | [US-05.2](f-05-oidc-rbac-and-claims/us-05.2-drop-scopes-the-user-cannot-grant.md) |
| SPIKE-14 | Replace stock JDBC and store SHA-256 hashes of codes and tokens before any shared database. | First shared environment |
| SPIKE-15 | Add Spring Session Redis and a Redis `OAuth2TokenSingleUseRegistry` before a second IdP instance. | Any second-instance work |
| SPIKE-16 | Give the gateway and Orders API Redis users that can `GET denylist:jti:*` only. | [US-07.6](f-07-resource-servers-key-rotation-denylist/us-07.6-check-the-denylist-on-the-gateway-and-orders-api-and-fail-closed.md) |
| SPIKE-17 | Keep a family row until the current refresh is expired or the family is revoked, and until no consumed hash remains. | Follow-up after [US-06.9](f-06-token-lifecycle-and-revocation/us-06.9-delete-expired-authorization-and-consumed-refresh-rows.md) |
| SPIKE-18 | Keep the deferred list closed until Milestone 5 finishes. Then take hashing, key wrapping, MFA, and DPoP first. | After Milestone 5 |

---

## SPIKE-01 — Public-client refresh tokens for `mobile-app`

**Decision:** Keep Spring's default through Milestone 5. `mobile-app` uses Authorization Code + PKCE, `client_authentication_method=none`, and no refresh token.

RFC 9700 and OAuth 2.1 let an authorization server refuse refresh tokens after a risk assessment. If a public client does receive a refresh token, the server must sender-constrain it or rotate it and revoke the family on reuse. Spring 7.2.1 still refuses to issue that token, and `PublicClientAuthenticationConverter` authenticates a public client only on an authorization-code request with `code_verifier`. A custom generator alone is not enough.

This IdP does not yet have DPoP, and refresh rotation lands in F-06. A 5-minute access token is the accepted learning trade-off.

After Milestone 5, a later ADR may add rotating refresh tokens for `mobile-app` only together with a custom refresh-grant client authentication converter and provider, reuse detection, and storage in the OS secure store. Prefer DPoP when that work starts. Do not issue a non-rotating refresh token to a public client.

## SPIKE-02 — Seed fixtures

**Decision:** Use the fixtures below. They are local-only. Put the plaintext values in migration comments. Store only Argon2id hashes.

Password hashing follows OWASP ASVS 5.0 Appendix C and the OWASP Password Storage Cheat Sheet: Argon2id, `m=19456` KiB, `t=2`, `p=1`. Configure the delegating encoder so new hashes use the `{argon2}` prefix. Keep `{bcrypt}` verification for migration. NIST SP 800-63B-4 requires a 15-character minimum for a password used as a single factor, so every seed password is a passphrase of at least 15 characters. Do not add composition rules.

Use RFC 2606 `example.test` emails. Use deterministic UUIDs so tests can assert `sub`.

### Users

| Username | Password | Email | User id | Role | Status |
|---|---|---|---|---|---|
| `alice` | `alice local passphrase` | `alice@example.test` | `11111111-1111-4111-8111-111111111111` | `USER` | `ACTIVE` |
| `admin` | `admin local passphrase` | `admin@example.test` | `22222222-2222-4222-8222-222222222222` | `ADMIN` | `ACTIVE` |
| `locked` | `locked local passphrase` | `locked@example.test` | `33333333-3333-4333-8333-333333333333` | `USER` | `LOCKED` |
| `disabled` | `disabled local passphrase` | `disabled@example.test` | `44444444-4444-4444-8444-444444444444` | `USER` | `DISABLED` |

`USER` receives `orders.read`. `ADMIN` receives `orders.read` and `orders.write`. `alice` is the read-only user for scope-drop tests.

Role ids: `USER` = `aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa`, `ADMIN` = `bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb`.  
Permission ids: `orders.read` = `cccccccc-cccc-4ccc-8ccc-cccccccccccc`, `orders.write` = `dddddddd-dddd-4ddd-8ddd-dddddddddddd`.

### Clients

The browser-facing BFF listens on `8090`. Ports `8080` and `8081` stay reserved for the gateway and Orders API.

| Client | Type | Auth method | Secret | Redirect URI | Post-logout URI | Grants | Scopes |
|---|---|---|---|---|---|---|---|
| `web-bff` | Confidential | `client_secret_basic` | `web-bff-local-only-secret` | `http://localhost:8090/login/oauth2/code/identity` | `http://localhost:8090/` | `authorization_code`, `refresh_token` | `openid`, `profile`, `email`, `orders.read`, `orders.write` |
| `orders-worker` | Confidential | `client_secret_basic` | `orders-worker-local-only-secret` | none | none | `client_credentials` | `orders.read` |
| `mobile-app` | Public | `none` | none | `http://127.0.0.1:8765/callback` | `http://127.0.0.1:8765/logged-out` | `authorization_code` | `openid`, `profile`, `email`, `orders.read` |

`http://localhost:8090/...` is not a loopback IP literal, so Spring applies exact redirect matching. Native `mobile-app` uses `http://127.0.0.1`, which RFC 8252 recommends over `localhost`. Spring allows any port on `127.0.0.1`. Register `post_logout_redirect_uris` now so RP-initiated logout can match them later.

All three clients keep `requireProofKey=true` and `requireAuthorizationConsent=false`. Token TTLs stay at the RFC values.

## SPIKE-03 — RP-initiated logout

**Decision:** After [US-06.7](f-06-token-lifecycle-and-revocation/us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md), enable Spring OIDC logout at `GET`/`POST /connect/logout`. Advertise `end_session_endpoint` in discovery.

Rules from OpenID Connect RP-Initiated Logout 1.0:

- Accept `id_token_hint`. If present, verify this IdP issued it. Accept an expired ID token when its `aud` matches a current or recent session.
- `post_logout_redirect_uri` must exactly match a registered `post_logout_redirect_uris` value.
- If `post_logout_redirect_uri` is present and `id_token_hint` is absent, do not redirect unless `client_id` identifies the client that owns that registered URI.
- Echo `state` on the post-logout redirect.
- End the IdP session and revoke every refresh family for that user, the same scope as `POST /logout`.
- Front-channel and back-channel Single Logout stay out of scope.

## SPIKE-04 — Automatic lockout

**Decision:** After [US-02.5](f-02-session-and-authentication/us-02.5-increment-failed-logins-after-login-already-works.md), add temporary lockout.

- After 10 consecutive failed passwords on an existing user, set `locked_until = now + 15 minutes`. Leave `status=ACTIVE`.
- `JpaUserDetailsService` already treats a future `locked_until` as locked.
- When `locked_until` is in the past, treat the account as unlocked and clear `locked_until` on the next successful load or login.
- Reset `failed_logins` to 0 on successful login.
- Do not increment `failed_logins` for an unknown username.
- Keep `status=LOCKED` as a manual or seeded state with no automatic expiry.
- Login errors stay generic.

NIST SP 800-63B-4 requires throttling and treats 100 consecutive failures as an upper bound. OWASP ASVS 5.0 requires documented anti-automation that does not create a permanent lockout an attacker can trigger. Redis already limits 10 failures per username and per IP per 15 minutes. The durable `locked_until` window survives a Redis flush and expires on its own, so an attacker cannot disable the account forever.

## SPIKE-05 — Token-endpoint rate limit

**Decision:** Count every `/oauth2/token` request. Fail closed if Redis is down. Reject with HTTP 429 and `Retry-After`.

| Caller | Key | Cap | TTL |
|---|---|---|---|
| Authenticated client | `rl:token:{client_id}` | 60 requests | 1 minute |
| Missing or failed client authentication | `rl:token:ip:{ip}` | 20 requests | 1 minute |

A BFF that refreshes many users can exceed a tiny per-client cap, so the authenticated cap is 60 per minute for local work. Unauthenticated floods never reach a trusted `client_id`, so they use the IP key. Count successes and failures. Token-endpoint abuse includes valid-looking floods, stolen-code guessing, and refresh replay.

## SPIKE-06 — Successful login and `rl:login:*`

**Decision:** On successful login, delete `rl:login:user:{username}`. Leave `rl:login:{ip}` until its TTL expires.

NIST SP 800-63B-4 says a successful authentication should reset the retry count for the authenticators that were used. Clearing the username counter follows that rule. Clearing the IP counter would let one correct password from a shared address reopen a password-spray budget.

## SPIKE-07 — Resource-server JWKS cache TTL

**Decision:** Keep the Spring Security default. `NimbusJwtDecoder` caches the JWK set in memory for 5 minutes. Do not supply a custom `Cache` unless that cache also expires after 5 minutes. Do not put JWKS in Redis.

Confirm the 5-minute TTL once in [US-07.4](f-07-resource-servers-key-rotation-denylist/us-07.4-rotate-signing-keys-and-keep-the-retiring-key-in-jwks.md). Then set:

`retire_after = rotation time + max(5 minutes, 30 minutes) + 60 seconds + 5 minutes = rotation time + 36 minutes`

Nimbus and Spring also refresh JWKS when a token arrives with an unknown `kid`. The overlap formula still includes the cache TTL so a verifier that has not yet seen the new `kid` can keep validating tokens signed by the retiring key.

## SPIKE-08 — Userinfo claim set

**Decision:** Follow OpenID Connect Core 1.0. Always return `sub` as the user UUID. Return a claim only when its scope was granted. Omit missing claims. Do not send nulls.

| Scope granted | Claims |
|---|---|
| any valid userinfo call | `sub` |
| `profile` | `preferred_username` = `users.username` |
| `email` | `email` = `users.email`, `email_verified` = `false` |

Seeded local accounts have no email-verification flow, so `email_verified` stays false. Keep `name`, `picture`, and other profile claims out until the schema stores them. Access tokens stay small. `/userinfo` requires a valid access token. An ID token presented as Bearer is rejected.

Register `email` on `web-bff` and `mobile-app` as in SPIKE-02.

## SPIKE-09 — Logout family scope

**Decision:** Confirm the [US-06.7](f-06-token-lifecycle-and-revocation/us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md) assumption.

- `POST /logout` and later `/connect/logout` end the IdP session and revoke every `ACTIVE` refresh family for that user id.
- `POST /oauth2/revoke` revokes only the family of the presented token.

RFC 9700 allows the authorization server to revoke refresh tokens on logout. Ending the IdP session is a user-wide security event. A client calling revoke is ending its own grant.

Map the session principal `username` to `users.id`, then revoke families by `user_id`.

## SPIKE-10 — Private JWK encryption

**Decision:** Local Milestone 2 may load the private JWK from an environment variable or a local file. Before any shared environment:

- Encrypt with AES-256-GCM.
- Use a unique 96-bit nonce per encryption and a 128-bit tag.
- Read the 256-bit key from `IDENTITY_KEY_ENCRYPTION_SECRET` as standard Base64.
- Store `nonce || ciphertext || tag` in `private_jwk_enc`, Base64-encoded.
- Refuse startup if the secret is missing in a shared profile.
- Never log the wrapping key or the private JWK.

## SPIKE-11 — Consent page

**Decision:** Keep `requireAuthorizationConsent=false` on `web-bff`, `mobile-app`, and `orders-worker`. These are first-party clients of this local IdP. Build the consent page only if a client sets the flag true. Spring's default is already false.

## SPIKE-12 — `principal_name` vs access-token `sub`

**Decision:** Leave Spring JDBC alone. `oauth2_authorization.principal_name` and `oauth2_authorization_consent.principal_name` store the form-login `username`. Access-token and ID-token `sub` stay the user UUID. Client-credentials `sub` stays `client_id`.

Keep both identifiers on the `UserDetails` implementation. Refresh families store `user_id`. Logout maps `username` to `users.id`. Do not change `UserDetails.getUsername()` to the UUID.

## SPIKE-13 — Scope drop vs `invalid_scope`

**Decision:** Keep the RFC drop rule. RFC 6749 and OAuth 2.1 allow the authorization server to partially ignore requested scope. If the granted scope differs from the request, the token response must include `scope`.

- Drop `orders.read` or `orders.write` when the user lacks the matching permission.
- Keep `openid`, `profile`, and `email` without an RBAC permission.
- Return the granted scope in the token response and in the access-token `scope` claim.
- Return `invalid_scope` when a requested scope is unknown, malformed, or not registered for the client.
- Return `invalid_scope` when intersection removes every requested scope.
- Client credentials stay limited to the client registration. There is no user permission check.

Clients must read the granted `scope`. A `USER` login that asked for `orders.write` still succeeds with a narrower token.

## SPIKE-14 — Hash tokens in a replacement JDBC service

**Decision:** Local milestones keep stock `JdbcOAuth2AuthorizationService` so `oauth2_authorization` stays inspectable. Before any shared database, replace that service.

- Store SHA-256 hashes of authorization codes, access-token values, and refresh-token values.
- Look up by hash.
- Keep the raw token only in the HTTP response to the client.
- Hashing a side table is not enough while `refresh_token_value` still holds the bearer secret.

Authorization codes and refresh tokens are high-entropy secrets, so SHA-256 is the right lookup hash. Passwords stay on Argon2id.

## SPIKE-15 — Second IdP instance

**Decision:** Milestones 1–5 stay on one process and servlet sessions. Before a second IdP instance:

- Enable Spring Session Redis.
- Replace the in-memory `OAuth2TokenSingleUseRegistry` with a Redis `SET NX` registry for authorization codes and refresh tokens.
- Keep PostgreSQL as the source of truth for reuse detection.
- Do not treat sticky sessions as a substitute.

## SPIKE-16 — Redis ACL for the gateway

**Decision:** When the gateway or Orders API shares this Redis, create separate users. Redis 7 ACLs:

```text
user gateway on ><gateway-secret> -@all +get %R~denylist:jti:*
user orders-api on ><orders-secret> -@all +get %R~denylist:jti:*
```

Those users cannot read `spring:session:*`, `rl:*`, or `rt:consumed:*`. The IdP keeps a broader user. Enable Redis authentication. Disable the default user or strip its dangerous commands in any shared environment.

## SPIKE-17 — Family cleanup after refresh expiry

**Decision:** Extend the cleanup job.

1. Delete `oauth2_authorization` rows whose codes and tokens are all expired.
2. Delete `consumed_refresh_token` rows whose `expires_at` is in the past.
3. Delete a `refresh_token_family` row only when both are true:
   - the family is `REVOKED`, or its current refresh token is expired and the matching authorization row is gone
   - no `consumed_refresh_token` row still references that family

Do not delete an `ACTIVE` family because one consumed hash expired while the current refresh token is still valid. Reuse detection needs consumed hashes until `expires_at`.

## SPIKE-18 — Deferred features

**Decision:** Keep these closed until Milestone 5 is done. Then take them in this order:

1. Hash tokens in the replacement JDBC authorization service (SPIKE-14), before any shared database.
2. AES-GCM wrapping of the private JWK (SPIKE-10), before any shared environment.
3. MFA, because a password-only IdP is below current ASVS Level 2 expectations.
4. DPoP, because RFC 9700 recommends sender-constrained access tokens.
5. Public-client refresh for `mobile-app`, only with rotation or DPoP (SPIKE-01).
6. Open registration, after login, PKCE, and token issuance are stable.
7. Spring Session Redis and a distributed single-use registry, before a second instance (SPIKE-15).
8. Consent UI, only if a client sets `requireAuthorizationConsent=true`.
9. `/oauth2/introspect`, only if a resource server cannot verify JWTs locally.
10. mTLS, device code, and token exchange, only when a client needs them.

Leave Redis authorization-code keys and a Redis JWKS cache out. Codes stay in PostgreSQL. Resource servers already cache JWKS in process. Keep OpenAPI off the IdP even though `springdoc` is on the classpath. Discovery, JWKS, and the protocol endpoints are the public surface.

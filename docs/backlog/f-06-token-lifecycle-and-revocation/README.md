# F-06 — Token lifecycle and revocation

[Backlog](../README.md) · [Milestones](../milestones.md) · [Spikes](../spikes.md)

Refresh families, rotation, reuse detection, concurrent refresh, revoke, logout, token rate limits, expired-row cleanup, and RP-initiated logout.

- **Depends on:** [F-04](../f-04-authorization-and-pkce/README.md), [F-05](../f-05-oidc-rbac-and-claims/README.md)
- **RFC milestone:** 4

## Stories

| ID | Story | File |
|---|---|---|
| US-06.1 | Create refresh family tables and hash helpers | [us-06.1-create-refresh-family-tables-and-hash-helpers.md](us-06.1-create-refresh-family-tables-and-hash-helpers.md) |
| US-06.2 | Open a refresh family when `web-bff` first receives a refresh token | [us-06.2-open-a-refresh-family-when-web-bff-first-receives-a-refresh-token.md](us-06.2-open-a-refresh-family-when-web-bff-first-receives-a-refresh-token.md) |
| US-06.3 | Rotate refresh tokens in one PostgreSQL transaction with a row lock | [us-06.3-rotate-refresh-tokens-in-one-postgresql-transaction-with-a-row-lock.md](us-06.3-rotate-refresh-tokens-in-one-postgresql-transaction-with-a-row-lock.md) |
| US-06.4 | Revoke the refresh family when a consumed token is presented | [us-06.4-revoke-the-refresh-family-when-a-consumed-token-is-presented.md](us-06.4-revoke-the-refresh-family-when-a-consumed-token-is-presented.md) |
| US-06.5 | Allow one winner when the same refresh token is used concurrently | [us-06.5-allow-one-winner-when-the-same-refresh-token-is-used-concurrently.md](us-06.5-allow-one-winner-when-the-same-refresh-token-is-used-concurrently.md) |
| US-06.6 | Revoke tokens through `POST /oauth2/revoke` | [us-06.6-revoke-tokens-through-post-oauth2-revoke.md](us-06.6-revoke-tokens-through-post-oauth2-revoke.md) |
| US-06.7 | End the IdP session and revoke refresh families on `POST /logout` | [us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md](us-06.7-end-the-idp-session-and-revoke-refresh-families-on-post-logout.md) |
| US-06.8 | Rate-limit `/oauth2/token` and fail closed | [us-06.8-rate-limit-oauth2-token-and-fail-closed.md](us-06.8-rate-limit-oauth2-token-and-fail-closed.md) |
| US-06.9 | Delete expired authorization and consumed-refresh rows | [us-06.9-delete-expired-authorization-and-consumed-refresh-rows.md](us-06.9-delete-expired-authorization-and-consumed-refresh-rows.md) |
| US-06.10 | Enable RP-initiated logout | [us-06.10-enable-rp-initiated-logout.md](us-06.10-enable-rp-initiated-logout.md) |

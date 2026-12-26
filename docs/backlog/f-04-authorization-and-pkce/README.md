# F-04 — Authorization and PKCE

[Backlog](../README.md) · [Milestones](../milestones.md) · [Spikes](../spikes.md)

Filter-chain split, PKCE, state and redirect checks, authorization codes, token exchange, JWT claims, client credentials, and rejected grants.

- **Depends on:** [F-02](../f-02-session-and-authentication/README.md), [F-03](../f-03-client-and-key-management/README.md)
- **RFC milestone:** 2

## Stories

| ID | Story | File |
|---|---|---|
| US-04.1 | Split Authorization Server and application filter chains | [us-04.1-split-authorization-server-and-application-filter-chains.md](us-04.1-split-authorization-server-and-application-filter-chains.md) |
| US-04.2 | Enforce S256 PKCE on `/oauth2/authorize` | [us-04.2-enforce-s256-pkce-on-oauth2-authorize.md](us-04.2-enforce-s256-pkce-on-oauth2-authorize.md) |
| US-04.3 | Require `state` and exact redirect URI match | [us-04.3-require-state-and-exact-redirect-uri-match.md](us-04.3-require-state-and-exact-redirect-uri-match.md) |
| US-04.4 | Issue a 60-second single-use authorization code | [us-04.4-issue-a-60-second-single-use-authorization-code.md](us-04.4-issue-a-60-second-single-use-authorization-code.md) |
| US-04.5 | Redeem the code with `code_verifier` and reject replay | [us-04.5-redeem-the-code-with-code-verifier-and-reject-replay.md](us-04.5-redeem-the-code-with-code-verifier-and-reject-replay.md) |
| US-04.6 | Issue RS256 access tokens with `sub` and `aud=orders-api` | [us-04.6-issue-rs256-access-tokens-with-sub-and-aud-orders-api.md](us-04.6-issue-rs256-access-tokens-with-sub-and-aud-orders-api.md) |
| US-04.7 | Issue client-credentials tokens for `orders-worker` | [us-04.7-issue-client-credentials-tokens-for-orders-worker.md](us-04.7-issue-client-credentials-tokens-for-orders-worker.md) |
| US-04.8 | Reject password and implicit grants | [us-04.8-reject-password-and-implicit-grants.md](us-04.8-reject-password-and-implicit-grants.md) |

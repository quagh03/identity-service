# F-05 — OIDC, RBAC, and claims

[Backlog](../README.md) · [Milestones](../milestones.md) · [Spikes](../spikes.md)

OIDC nonce, scope intersection with RBAC, userinfo, granted scope claims, and the public mobile client.

- **Depends on:** [F-04](../f-04-authorization-and-pkce/README.md)
- **RFC milestone:** 3

## Stories

| ID | Story | File |
|---|---|---|
| US-05.1 | Enable OIDC and require `nonce` on `openid` authorize | [us-05.1-enable-oidc-and-require-nonce-on-openid-authorize.md](us-05.1-enable-oidc-and-require-nonce-on-openid-authorize.md) |
| US-05.2 | Drop scopes the user cannot grant | [us-05.2-drop-scopes-the-user-cannot-grant.md](us-05.2-drop-scopes-the-user-cannot-grant.md) |
| US-05.3 | Serve `/userinfo` for a valid access token | [us-05.3-serve-userinfo-for-a-valid-access-token.md](us-05.3-serve-userinfo-for-a-valid-access-token.md) |
| US-05.4 | Put `scope` on the access token after intersection | [us-05.4-put-scope-on-the-access-token-after-intersection.md](us-05.4-put-scope-on-the-access-token-after-intersection.md) |
| US-05.5 | Seed `mobile-app` as a public PKCE client with no refresh token | [us-05.5-seed-mobile-app-as-a-public-pkce-client-with-no-refresh-token.md](us-05.5-seed-mobile-app-as-a-public-pkce-client-with-no-refresh-token.md) |

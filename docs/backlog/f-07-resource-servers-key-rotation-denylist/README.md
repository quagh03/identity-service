# F-07 — Resource servers, key rotation, and denylist

[Backlog](../README.md) · [Milestones](../milestones.md) · [Spikes](../spikes.md)

Orders API and gateway JWT validation, role claims, signing-key rotation, denylist writes, and fail-closed denylist checks.

- **Depends on:** [F-03](../f-03-client-and-key-management/README.md), [F-05](../f-05-oidc-rbac-and-claims/README.md), [F-06](../f-06-token-lifecycle-and-revocation/README.md)
- **RFC milestone:** 5

## Stories

| ID | Story | File |
|---|---|---|
| US-07.1 | Validate JWTs on Orders API with JWKS, issuer, audience, and scope | [us-07.1-validate-jwts-on-orders-api-with-jwks-issuer-audience-and-scope.md](us-07.1-validate-jwts-on-orders-api-with-jwks-issuer-audience-and-scope.md) |
| US-07.2 | Put the same JWT checks on the API Gateway | [us-07.2-put-the-same-jwt-checks-on-the-api-gateway.md](us-07.2-put-the-same-jwt-checks-on-the-api-gateway.md) |
| US-07.3 | Add `roles` to access tokens and map them on the resource server | [us-07.3-add-roles-to-access-tokens-and-map-them-on-the-resource-server.md](us-07.3-add-roles-to-access-tokens-and-map-them-on-the-resource-server.md) |
| US-07.4 | Rotate signing keys and keep the retiring key in JWKS | [us-07.4-rotate-signing-keys-and-keep-the-retiring-key-in-jwks.md](us-07.4-rotate-signing-keys-and-keep-the-retiring-key-in-jwks.md) |
| US-07.5 | Write denylist keys on logout, revoke, reuse, and code replay | [us-07.5-write-denylist-keys-on-logout-revoke-reuse-and-code-replay.md](us-07.5-write-denylist-keys-on-logout-revoke-reuse-and-code-replay.md) |
| US-07.6 | Check the denylist on the gateway and Orders API and fail closed | [us-07.6-check-the-denylist-on-the-gateway-and-orders-api-and-fail-closed.md](us-07.6-check-the-denylist-on-the-gateway-and-orders-api-and-fail-closed.md) |

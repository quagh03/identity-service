# F-03 — Client and key management

[Backlog](../README.md) · [Milestones](../milestones.md) · [Spikes](../spikes.md)

Authorization Server JDBC tables, seeded clients, persisted RSA key, JWKS, and OIDC discovery.

- **Depends on:** [F-01](../f-01-platform-and-storage/README.md)
- **RFC milestone:** 2

## Stories

| ID | Story | File |
|---|---|---|
| US-03.1 | Create Authorization Server JDBC tables | [us-03.1-create-authorization-server-jdbc-tables.md](us-03.1-create-authorization-server-jdbc-tables.md) |
| US-03.2 | Seed `web-bff` and `orders-worker` | [us-03.2-seed-web-bff-and-orders-worker.md](us-03.2-seed-web-bff-and-orders-worker.md) |
| US-03.3 | Persist one RSA signing key and publish it after restart | [us-03.3-persist-one-rsa-signing-key-and-publish-it-after-restart.md](us-03.3-persist-one-rsa-signing-key-and-publish-it-after-restart.md) |
| US-03.4 | Expose JWKS and OIDC discovery | [us-03.4-expose-jwks-and-oidc-discovery.md](us-03.4-expose-jwks-and-oidc-discovery.md) |

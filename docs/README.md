# Documentation

This folder holds the Identity Service design and the implementation backlog.

## Architecture

Start at [architecture/README.md](architecture/README.md).

- [System design RFC](architecture/system-design.md) — protocol, schema, Spring Security internals, and milestones
- [Architecture and ADR viewer](architecture/architecture-viewer.html) — diagrams, ADRs, and open decisions (`arch-overview`, `seq-pkce`, `adr-refresh-rotation`, and related records)

## Implementation backlog

Start at [backlog/README.md](backlog/README.md). Stories are grouped by feature:

| Feature | Folder |
|---|---|
| F-01 Platform and storage foundation | [backlog/f-01-platform-and-storage](backlog/f-01-platform-and-storage/README.md) |
| F-02 Session and authentication | [backlog/f-02-session-and-authentication](backlog/f-02-session-and-authentication/README.md) |
| F-03 Client and key management | [backlog/f-03-client-and-key-management](backlog/f-03-client-and-key-management/README.md) |
| F-04 Authorization and PKCE | [backlog/f-04-authorization-and-pkce](backlog/f-04-authorization-and-pkce/README.md) |
| F-05 OIDC, RBAC, and claims | [backlog/f-05-oidc-rbac-and-claims](backlog/f-05-oidc-rbac-and-claims/README.md) |
| F-06 Token lifecycle and revocation | [backlog/f-06-token-lifecycle-and-revocation](backlog/f-06-token-lifecycle-and-revocation/README.md) |
| F-07 Resource servers, key rotation, and denylist | [backlog/f-07-resource-servers-key-rotation-denylist](backlog/f-07-resource-servers-key-rotation-denylist/README.md) |

Planning pages: [milestones](backlog/milestones.md), [spike decisions](backlog/spikes.md).

## Contributing

- [Coding conventions](coding-conventions.md)
- [Commit conventions](commit-conventions.md)
- [Pull request template](pull-request-template.md)
- CI workflow: [`.github/workflows/ci.yml`](../.github/workflows/ci.yml)

# identity-service

OAuth 2.1 / OIDC Identity Provider for local microservice work.

- Documentation index: [docs/README.md](docs/README.md)
- Design RFC: [docs/architecture/system-design.md](docs/architecture/system-design.md)
- Architecture and ADR log: [docs/architecture/architecture-viewer.html](docs/architecture/architecture-viewer.html)
- Implementation backlog: [docs/backlog/README.md](docs/backlog/README.md)
- Coding conventions: [docs/coding-conventions.md](docs/coding-conventions.md)
- Commit conventions: [docs/commit-conventions.md](docs/commit-conventions.md)
- Pull request template: [docs/pull-request-template.md](docs/pull-request-template.md)

The Identity Service listens on port 9000. Issuer for local work: `http://localhost:9000`.

## Local storage

Start PostgreSQL 16 and Redis 7 from Compose. The Spring app runs on the host.

```bash
docker compose up -d --wait
docker compose ps
docker exec identity-service-redis redis-cli CONFIG GET maxmemory-policy
```

Both containers should report healthy. Redis `maxmemory-policy` should be `noeviction`. Named volumes keep data across container recreate.

## Schema and seed accounts

On startup, Flyway creates the IAM tables and seeds the four local accounts from SPIKE-02. Hibernate `ddl-auto` stays `validate`, so Flyway owns the schema. Local-only seed passwords live in the Flyway comments, not in application logs.

## CI

GitHub Actions runs on every pull request commit, on pushes to `develop`, and on manual dispatch. The workflow assembles the jar, runs `./gradlew test`, and uploads the test report. Later stories that use Testcontainers need Docker; GitHub-hosted Ubuntu runners already provide it.
